package com.tripmind.app;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public final class TripStore extends SQLiteOpenHelper {
    public static final class TrackingRecord {
        public long startedAt, durationMinutes;
        public float steps, distanceMeters, acceleration, rotation, heading;
        public int pointCount;
        public String route="";
    }
    public TripStore(Context c){super(c,"tripmind.db",null,3);}
    @Override public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE IF NOT EXISTS trips (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at INTEGER NOT NULL, data TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS tracking_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT, started_at INTEGER NOT NULL, duration_min INTEGER NOT NULL, steps REAL NOT NULL, distance_m REAL NOT NULL, points_count INTEGER NOT NULL, acceleration REAL NOT NULL, rotation REAL NOT NULL, heading REAL NOT NULL, route TEXT NOT NULL)");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){
        db.execSQL("CREATE TABLE IF NOT EXISTS trips (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at INTEGER NOT NULL, data TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS tracking_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT, started_at INTEGER NOT NULL, duration_min INTEGER NOT NULL, steps REAL NOT NULL, distance_m REAL NOT NULL, points_count INTEGER NOT NULL, acceleration REAL NOT NULL, rotation REAL NOT NULL, heading REAL NOT NULL, route TEXT NOT NULL)");
    }
    @Override public void onDowngrade(SQLiteDatabase db,int oldVersion,int newVersion){
        db.execSQL("CREATE TABLE IF NOT EXISTS trips (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at INTEGER NOT NULL, data TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS tracking_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT, started_at INTEGER NOT NULL, duration_min INTEGER NOT NULL, steps REAL NOT NULL, distance_m REAL NOT NULL, points_count INTEGER NOT NULL, acceleration REAL NOT NULL, rotation REAL NOT NULL, heading REAL NOT NULL, route TEXT NOT NULL)");
    }
    public List<TripPlanner.Plan> all(){List<TripPlanner.Plan> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id,data FROM trips ORDER BY id DESC",null)){
            while(c.moveToNext())try{TripPlanner.Plan p=TripPlanner.Plan.fromJson(new JSONObject(c.getString(1)));p.savedId=c.getLong(0);result.add(p);}catch(Exception ignored){}
        }catch(Exception ignored){}return result;}
    public boolean save(TripPlanner.Plan plan){try{ContentValues values=new ContentValues();values.put("created_at",plan.createdAt);values.put("data",plan.toJson().toString());if(plan.savedId>=0)return getWritableDatabase().update("trips",values,"id=?",new String[]{String.valueOf(plan.savedId)})==1;plan.savedId=getWritableDatabase().insertOrThrow("trips",null,values);return plan.savedId>=0;}catch(Exception e){return false;}}
    public boolean delete(TripPlanner.Plan plan){return plan.savedId>=0&&getWritableDatabase().delete("trips","id=?",new String[]{String.valueOf(plan.savedId)})==1;}
    public boolean saveTracking(TrackingRecord record){try{
        ContentValues values=new ContentValues();values.put("started_at",record.startedAt);values.put("duration_min",record.durationMinutes);values.put("steps",record.steps);values.put("distance_m",record.distanceMeters);values.put("points_count",record.pointCount);values.put("acceleration",record.acceleration);values.put("rotation",record.rotation);values.put("heading",record.heading);values.put("route",record.route);
        return getWritableDatabase().insertOrThrow("tracking_sessions",null,values)>=0;
    }catch(Exception e){return false;}}
    public List<TrackingRecord> trackingHistory(int limit){List<TrackingRecord> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT started_at,duration_min,steps,distance_m,points_count,acceleration,rotation,heading,route FROM tracking_sessions ORDER BY id DESC LIMIT ?",new String[]{String.valueOf(Math.max(1,Math.min(limit,50)))})){
            while(c.moveToNext()){TrackingRecord r=new TrackingRecord();r.startedAt=c.getLong(0);r.durationMinutes=c.getLong(1);r.steps=c.getFloat(2);r.distanceMeters=c.getFloat(3);r.pointCount=c.getInt(4);r.acceleration=c.getFloat(5);r.rotation=c.getFloat(6);r.heading=c.getFloat(7);r.route=c.getString(8);result.add(r);}
        }catch(Exception ignored){}return result;}
}
