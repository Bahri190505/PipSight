package com.pipsight.app.data;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Double;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class TradeDao_Impl implements TradeDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Trade> __insertionAdapterOfTrade;

  private final Converters __converters = new Converters();

  private final EntityDeletionOrUpdateAdapter<Trade> __deletionAdapterOfTrade;

  public TradeDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfTrade = new EntityInsertionAdapter<Trade>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `trades` (`id`,`symbol`,`direction`,`entry`,`exit`,`stopLoss`,`takeProfit`,`lotSize`,`date`,`strategy`,`notes`,`screenshotUri`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Trade entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getSymbol());
        final String _tmp = __converters.fromDirection(entity.getDirection());
        statement.bindString(3, _tmp);
        statement.bindDouble(4, entity.getEntry());
        if (entity.getExit() == null) {
          statement.bindNull(5);
        } else {
          statement.bindDouble(5, entity.getExit());
        }
        statement.bindDouble(6, entity.getStopLoss());
        statement.bindDouble(7, entity.getTakeProfit());
        statement.bindDouble(8, entity.getLotSize());
        statement.bindLong(9, entity.getDate());
        statement.bindString(10, entity.getStrategy());
        statement.bindString(11, entity.getNotes());
        if (entity.getScreenshotUri() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getScreenshotUri());
        }
      }
    };
    this.__deletionAdapterOfTrade = new EntityDeletionOrUpdateAdapter<Trade>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `trades` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Trade entity) {
        statement.bindLong(1, entity.getId());
      }
    };
  }

  @Override
  public Object insert(final Trade trade, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfTrade.insert(trade);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final Trade trade, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfTrade.handle(trade);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<Trade>> observeTrades() {
    final String _sql = "SELECT * FROM trades ORDER BY date DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"trades"}, new Callable<List<Trade>>() {
      @Override
      @NonNull
      public List<Trade> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfSymbol = CursorUtil.getColumnIndexOrThrow(_cursor, "symbol");
          final int _cursorIndexOfDirection = CursorUtil.getColumnIndexOrThrow(_cursor, "direction");
          final int _cursorIndexOfEntry = CursorUtil.getColumnIndexOrThrow(_cursor, "entry");
          final int _cursorIndexOfExit = CursorUtil.getColumnIndexOrThrow(_cursor, "exit");
          final int _cursorIndexOfStopLoss = CursorUtil.getColumnIndexOrThrow(_cursor, "stopLoss");
          final int _cursorIndexOfTakeProfit = CursorUtil.getColumnIndexOrThrow(_cursor, "takeProfit");
          final int _cursorIndexOfLotSize = CursorUtil.getColumnIndexOrThrow(_cursor, "lotSize");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfStrategy = CursorUtil.getColumnIndexOrThrow(_cursor, "strategy");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfScreenshotUri = CursorUtil.getColumnIndexOrThrow(_cursor, "screenshotUri");
          final List<Trade> _result = new ArrayList<Trade>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Trade _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpSymbol;
            _tmpSymbol = _cursor.getString(_cursorIndexOfSymbol);
            final TradeDirection _tmpDirection;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfDirection);
            _tmpDirection = __converters.toDirection(_tmp);
            final double _tmpEntry;
            _tmpEntry = _cursor.getDouble(_cursorIndexOfEntry);
            final Double _tmpExit;
            if (_cursor.isNull(_cursorIndexOfExit)) {
              _tmpExit = null;
            } else {
              _tmpExit = _cursor.getDouble(_cursorIndexOfExit);
            }
            final double _tmpStopLoss;
            _tmpStopLoss = _cursor.getDouble(_cursorIndexOfStopLoss);
            final double _tmpTakeProfit;
            _tmpTakeProfit = _cursor.getDouble(_cursorIndexOfTakeProfit);
            final double _tmpLotSize;
            _tmpLotSize = _cursor.getDouble(_cursorIndexOfLotSize);
            final long _tmpDate;
            _tmpDate = _cursor.getLong(_cursorIndexOfDate);
            final String _tmpStrategy;
            _tmpStrategy = _cursor.getString(_cursorIndexOfStrategy);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final String _tmpScreenshotUri;
            if (_cursor.isNull(_cursorIndexOfScreenshotUri)) {
              _tmpScreenshotUri = null;
            } else {
              _tmpScreenshotUri = _cursor.getString(_cursorIndexOfScreenshotUri);
            }
            _item = new Trade(_tmpId,_tmpSymbol,_tmpDirection,_tmpEntry,_tmpExit,_tmpStopLoss,_tmpTakeProfit,_tmpLotSize,_tmpDate,_tmpStrategy,_tmpNotes,_tmpScreenshotUri);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
