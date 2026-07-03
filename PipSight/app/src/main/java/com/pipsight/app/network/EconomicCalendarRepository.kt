package com.pipsight.app.network

import com.pipsight.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class EconomicCalendarRepository {
    suspend fun loadEvents(): List<EconomicEvent> = withContext(Dispatchers.IO) {
        val realtimeEvents = loadFinnhubCalendar()
        val officialEvents = buildList {
            addAll(realtimeEvents)
            addAll(loadFomcMeetingCalendar())
            addAll(loadFederalReserveEvents())
            addAll(loadBlsMacroIndicators())
        }
            .distinctBy { "${it.title}-${it.date}-${it.time}-${it.source}" }
            .sortedWith(compareBy<EconomicEvent> { statusRank(it.status) }.thenBy { impactRank(it.impact) }.thenBy { it.date })

        officialEvents.ifEmpty { fallbackEvents() }
    }

    private fun loadFinnhubCalendar(): List<EconomicEvent> = runCatching {
        val token = BuildConfig.FINNHUB_API_KEY.trim()
        if (token.isBlank()) return@runCatching emptyList()

        val today = LocalDate.now()
        val from = today.minusDays(1).format(apiDateFormat)
        val to = today.plusDays(7).format(apiDateFormat)
        val url = "https://finnhub.io/api/v1/calendar/economic?from=$from&to=$to&token=${urlEncode(token)}"
        val payload = JSONObject(readUrl(url))
        val calendar = payload.optJSONArray("economicCalendar")
            ?: payload.optJSONArray("data")
            ?: JSONArray()

        (0 until calendar.length()).mapNotNull { index ->
            val item = calendar.optJSONObject(index) ?: return@mapNotNull null
            val title = item.firstText("event", "title", "name")
            if (title.isBlank()) return@mapNotNull null

            val country = item.firstText("country", "countryCode").ifBlank { "US" }.uppercase()
            val eventDateTime = parseEventDateTime(item.firstText("time", "date", "datetime"))
            val eventDate = eventDateTime?.toLocalDate() ?: LocalDate.now()
            val status = statusFor(eventDate)

            EconomicEvent(
                title = title,
                currency = currencyForCountry(country),
                impact = normalizeImpact(item.firstText("impact", "importance")),
                time = eventDateTime?.format(timeFormat) ?: item.firstText("time").ifBlank { "Scheduled" },
                forecast = item.firstText("estimate", "forecast").ifBlank { null },
                previous = item.firstText("prev", "previous").ifBlank { null },
                actual = item.firstText("actual").ifBlank { if (status == "Upcoming") "Awaiting release" else null },
                date = eventDate.format(displayDateFormat),
                status = status,
                groupLabel = groupLabelFor(eventDate),
                countryCode = country,
                source = "Finnhub Economic Calendar",
                sourceUrl = "https://finnhub.io/docs/api/economic-calendar",
                tradingNote = tradingNoteFor(title, country, status)
            )
        }
    }.getOrDefault(emptyList())

    private fun loadFomcMeetingCalendar(): List<EconomicEvent> = runCatching {
        val html = readUrl(FOMC_CALENDAR_URL)
        val lines = htmlToLines(html)
        val today = LocalDate.now()
        val currentYear = today.year
        val supportedYears = setOf(currentYear - 1, currentYear, currentYear + 1)
        val events = mutableListOf<EconomicEvent>()
        var activeYear: Int? = null
        var activeMonth: String? = null

        lines.forEach { line ->
            val yearMatch = Regex("""^(20\d{2})\s+FOMC Meetings$""").find(line)
            if (yearMatch != null) {
                activeYear = yearMatch.groupValues[1].toIntOrNull()
                activeMonth = null
                return@forEach
            }

            val year = activeYear
            if (year == null || year !in supportedYears) return@forEach

            if (monthNumber(line) != null) {
                activeMonth = line
                return@forEach
            }

            val month = activeMonth ?: return@forEach
            val dateMatch = Regex("""^(\d{1,2})(?:-(\d{1,2}))?(\*)?(?:\s+\(notation vote\))?$""").find(line)
                ?: return@forEach
            val startDay = dateMatch.groupValues[1].toInt()
            val endDay = dateMatch.groupValues[2].takeIf { it.isNotBlank() }?.toInt() ?: startDay
            val hasProjection = dateMatch.groupValues[3].isNotBlank()
            val startMonth = monthNumber(month) ?: return@forEach
            val endMonth = if (endDay < startDay) startMonth.plus(1) else startMonth
            val startDate = LocalDate.of(year, startMonth, startDay)
            val endDate = LocalDate.of(year, endMonth, endDay)
            val status = when {
                today.isBefore(startDate) -> "Upcoming"
                today.isAfter(endDate) -> "Released"
                else -> "Today"
            }
            val monthLabel = if (startMonth == endMonth) {
                startMonth.getDisplayName(java.time.format.TextStyle.SHORT, Locale.US)
            } else {
                "${startMonth.getDisplayName(java.time.format.TextStyle.SHORT, Locale.US)}/${endMonth.getDisplayName(java.time.format.TextStyle.SHORT, Locale.US)}"
            }
            val dayLabel = if (startDay == endDay) "$startDay" else "$startDay-$endDay"

            events += EconomicEvent(
                title = "FOMC Meeting",
                currency = "USD",
                impact = "High",
                time = "2:00 PM ET",
                forecast = if (hasProjection) "Rate decision + SEP" else "Rate decision + statement",
                previous = null,
                actual = if (status == "Upcoming") "Scheduled" else "Statement/minutes available",
                date = "$monthLabel $dayLabel, $year",
                status = status,
                groupLabel = groupLabelFor(startDate),
                countryCode = "US",
                source = "Federal Reserve FOMC Calendar",
                sourceUrl = FOMC_CALENDAR_URL,
                tradingNote = if (status == "Upcoming") {
                    "Upcoming FOMC. Hindari entry agresif pada XAUUSD dan USD pair 30 menit sebelum/sesudah statement."
                } else {
                    "Released FOMC. Buka source untuk membaca statement/minutes resmi sebelum evaluasi trade."
                }
            )
        }

        events
            .filter { it.status != "Released" || it.date.contains("${today.year}") }
            .take(14)
    }.getOrDefault(emptyList())

    private fun loadFederalReserveEvents(): List<EconomicEvent> = runCatching {
        val xml = readUrl("https://www.federalreserve.gov/feeds/press_monetary.xml")
        parseRss(xml)
            .filter { item ->
                val text = "${item.title} ${item.description}".lowercase()
                text.contains("fomc") ||
                    text.contains("federal open market committee") ||
                    text.contains("monetary policy")
            }
            .take(3)
            .map { item ->
                EconomicEvent(
                    title = item.title.ifBlank { "FOMC Monetary Policy Update" },
                    currency = "USD",
                    impact = "High",
                    time = "Fed",
                    forecast = "Market expects policy signal",
                    previous = null,
                    actual = "Official statement",
                    date = item.pubDate.ifBlank { "Federal Reserve" },
                    status = "Released",
                    groupLabel = "KONTEKS TERDAHULU",
                    countryCode = "US",
                    source = "Federal Reserve",
                    sourceUrl = item.link,
                    tradingNote = "High impact untuk XAUUSD, EURUSD, GBPUSD. Gunakan untuk review bias setelah rilis."
                )
            }
    }.getOrDefault(emptyList())

    private fun loadBlsMacroIndicators(): List<EconomicEvent> {
        val series = listOf(
            BlsSeries("WPUFD4", "PPI Final Demand", "Inflation pressure proxy", "PPI kuat biasanya mendukung USD dan dapat menekan XAUUSD."),
            BlsSeries("CUUR0000SA0", "CPI All Urban Consumers", "Consumer inflation", "CPI adalah high-impact news; spread dan slippage bisa melebar saat rilis."),
            BlsSeries("CES0000000001", "Non-Farm Payrolls", "Labor market strength", "NFP sering memicu spike besar pada USD pair dan gold."),
            BlsSeries("LNS14000000", "Unemployment Rate", "Labor market risk", "Gabungkan dengan NFP sebelum mengambil bias USD.")
        )

        return series.mapNotNull { item ->
            runCatching {
                val json = readUrl("https://api.bls.gov/publicAPI/v1/timeseries/data/${item.id}")
                val latest = JSONObject(json)
                    .getJSONArray("Results")
                    .getJSONObject(0)
                    .getJSONArray("series")
                    .getJSONObject(0)
                    .getJSONArray("data")
                    .getJSONObject(0)

                EconomicEvent(
                    title = item.title,
                    currency = "USD",
                    impact = if (item.title.contains("Unemployment")) "Medium" else "High",
                    time = "BLS",
                    forecast = item.forecast,
                    previous = null,
                    actual = latest.getString("value"),
                    date = "${latest.optString("periodName")} ${latest.optString("year")}",
                    status = "Released",
                    groupLabel = "KONTEKS TERDAHULU",
                    countryCode = "US",
                    source = "U.S. BLS",
                    sourceUrl = "https://www.bls.gov/developers/",
                    tradingNote = item.note
                )
            }.getOrNull()
        }
    }

    private fun fallbackEvents(): List<EconomicEvent> {
        val now = LocalDateTime.now()
        val templates = listOf(
            PreviewEvent("Dallas Fed Manufacturing Index", "US", "USD", "High", now.minusMinutes(55), "Released"),
            PreviewEvent("3-Month Bill Auction", "US", "USD", "Low", now.minusMinutes(18), "Released"),
            PreviewEvent("ECB President Lagarde Speech", "EMU", "EUR", "Medium", now.plusHours(1), "Upcoming"),
            PreviewEvent("Retail Sales MoM", "KR", "KRW", "High", now.plusHours(7), "Upcoming"),
            PreviewEvent("Industrial Production MoM", "KR", "KRW", "High", now.plusHours(7), "Upcoming"),
            PreviewEvent("Industrial Production YoY", "JP", "JPY", "Medium", now.plusHours(8), "Upcoming"),
            PreviewEvent("RBA Meeting Minutes", "AU", "AUD", "High", now.plusHours(9), "Upcoming"),
            PreviewEvent("NBS Manufacturing PMI", "CN", "CNY", "High", now.plusHours(9), "Upcoming"),
            PreviewEvent("FOMC Meeting", "US", "USD", "High", now.plusDays(2).withHour(13).withMinute(0), "Upcoming"),
            PreviewEvent("PPI Final Demand", "US", "USD", "High", now.plusDays(3).withHour(19).withMinute(30), "Upcoming")
        )

        return templates.map { item ->
            EconomicEvent(
                title = item.title,
                currency = item.currency,
                impact = item.impact,
                time = relativeTime(item.dateTime),
                forecast = if (item.status == "Upcoming") "Awaiting release" else "Published",
                previous = "-",
                actual = if (item.status == "Upcoming") "Scheduled" else "Released",
                date = item.dateTime.toLocalDate().format(displayDateFormat),
                status = item.status,
                groupLabel = if (item.status == "Released") "KONTEKS TERDAHULU" else groupLabelFor(item.dateTime.toLocalDate()),
                countryCode = item.country,
                source = "Preview Calendar",
                sourceUrl = "",
                tradingNote = "Fallback preview. Isi FINNHUB_API_KEY di gradle.properties untuk kalender ekonomi realtime/upcoming."
            )
        }
    }

    private fun readUrl(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "PipSight-Android")
        }

        return connection.inputStream.bufferedReader().use { it.readText() }
    }

    private fun htmlToLines(html: String): List<String> {
        return html
            .replace(Regex("(?is)<script.*?</script>|<style.*?</style>"), " ")
            .replace(Regex("(?i)<br\\s*/?>|</(p|div|h[1-6]|li|tr|td|th)>"), "\n")
            .replace(Regex("<[^>]+>"), "\n")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&#8211;", "-")
            .replace("&#8212;", "-")
            .lines()
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotBlank() }
    }

    private fun parseRss(xml: String): List<RssItem> {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))
        val items = mutableListOf<RssItem>()
        var insideItem = false
        var tagName = ""
        var title = ""
        var link = ""
        var pubDate = ""
        var description = ""

        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> {
                    tagName = parser.name
                    if (tagName == "item") {
                        insideItem = true
                        title = ""
                        link = ""
                        pubDate = ""
                        description = ""
                    }
                }
                XmlPullParser.TEXT -> if (insideItem) {
                    when (tagName) {
                        "title" -> title += parser.text
                        "link" -> link += parser.text
                        "pubDate" -> pubDate += parser.text
                        "description" -> description += parser.text
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name == "item") {
                    items += RssItem(title.trim(), link.trim(), pubDate.trim(), description.trim())
                    insideItem = false
                }
            }
            parser.next()
        }
        return items
    }

    private fun JSONObject.firstText(vararg keys: String): String {
        keys.forEach { key ->
            val value = optString(key, "")
            if (value.isNotBlank() && value != "null") return value
        }
        return ""
    }

    private fun parseEventDateTime(raw: String): LocalDateTime? {
        val cleaned = raw.replace("T", " ").replace("Z", "").trim()
        val patterns = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd"
        )
        return patterns.firstNotNullOfOrNull { pattern ->
            runCatching {
                if (pattern == "yyyy-MM-dd") {
                    LocalDate.parse(cleaned.take(10), DateTimeFormatter.ofPattern(pattern)).atStartOfDay()
                } else {
                    LocalDateTime.parse(cleaned.take(pattern.length), DateTimeFormatter.ofPattern(pattern))
                }
            }.getOrNull()
        }
    }

    private fun relativeTime(dateTime: LocalDateTime): String {
        val now = LocalDateTime.now()
        val minutes = Duration.between(now, dateTime).toMinutes()
        return when {
            minutes > 60 -> "Dalam ${minutes / 60} jam"
            minutes in 1..60 -> "Dalam $minutes menit"
            minutes in -60..0 -> "${kotlin.math.abs(minutes)} menit yang lalu"
            minutes < -60 -> "${dateTime.format(timeFormat)} - ${kotlin.math.abs(minutes / 60)} jam yang lalu"
            else -> dateTime.format(timeFormat)
        }
    }

    private fun groupLabelFor(date: LocalDate): String {
        val today = LocalDate.now()
        return when {
            date.isBefore(today) -> "KONTEKS TERDAHULU"
            date == today -> "HARI INI"
            date == today.plusDays(1) -> "BESOK"
            else -> date.format(sectionDateFormat).uppercase(Locale.US)
        }
    }

    private fun statusFor(date: LocalDate): String = when {
        date.isBefore(LocalDate.now(ZoneId.systemDefault())) -> "Released"
        date == LocalDate.now(ZoneId.systemDefault()) -> "Today"
        else -> "Upcoming"
    }

    private fun normalizeImpact(value: String): String = when (value.trim().lowercase()) {
        "3", "high", "red" -> "High"
        "2", "medium", "moderate", "orange" -> "Medium"
        else -> "Low"
    }

    private fun tradingNoteFor(title: String, country: String, status: String): String {
        val market = if (country == "US") "XAUUSD dan USD pair" else "pair terkait $country"
        return if (status == "Upcoming" || status == "Today") {
            "Upcoming high-impact watchlist. Hindari entry agresif pada $market menjelang rilis."
        } else {
            "Released data. Bandingkan actual vs forecast untuk evaluasi bias $market."
        }
    }

    private fun currencyForCountry(country: String): String = when (country.uppercase()) {
        "US" -> "USD"
        "JP" -> "JPY"
        "EU", "EMU", "EA" -> "EUR"
        "GB", "UK" -> "GBP"
        "AU" -> "AUD"
        "NZ" -> "NZD"
        "CN" -> "CNY"
        "KR" -> "KRW"
        "CA" -> "CAD"
        "CH" -> "CHF"
        else -> country.uppercase()
    }

    private fun impactRank(impact: String): Int = when (impact.lowercase()) {
        "high" -> 0
        "medium" -> 1
        else -> 2
    }

    private fun statusRank(status: String): Int = when (status.lowercase()) {
        "today" -> 0
        "upcoming" -> 1
        "released" -> 2
        else -> 3
    }

    private fun monthNumber(month: String): Month? = when (month.lowercase()) {
        "january", "jan/feb" -> Month.JANUARY
        "february" -> Month.FEBRUARY
        "march" -> Month.MARCH
        "april", "apr/may" -> Month.APRIL
        "may" -> Month.MAY
        "june" -> Month.JUNE
        "july" -> Month.JULY
        "august" -> Month.AUGUST
        "september" -> Month.SEPTEMBER
        "october", "oct/nov" -> Month.OCTOBER
        "november" -> Month.NOVEMBER
        "december" -> Month.DECEMBER
        else -> null
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private data class RssItem(val title: String, val link: String, val pubDate: String, val description: String)
    private data class BlsSeries(val id: String, val title: String, val forecast: String, val note: String)
    private data class PreviewEvent(
        val title: String,
        val country: String,
        val currency: String,
        val impact: String,
        val dateTime: LocalDateTime,
        val status: String
    )

    companion object {
        private const val FOMC_CALENDAR_URL = "https://www.federalreserve.gov/monetarypolicy/fomccalendars.htm"
        private val apiDateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
        private val displayDateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)
        private val sectionDateFormat = DateTimeFormatter.ofPattern("dd MMM", Locale.US)
        private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    }
}
