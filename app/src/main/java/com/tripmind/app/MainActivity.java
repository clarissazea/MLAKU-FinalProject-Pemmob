package com.tripmind.app;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.view.WindowCompat;
import com.tripmind.app.databinding.ActivityMainBinding;
import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.api.IGeoPoint;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

public class MainActivity extends AppCompatActivity implements SensorEventListener, LocationListener {
    private ActivityMainBinding binding;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private TripStore store;
    private final List<GeoPoint> track=new ArrayList<>();
    private LocationManager locationManager;
    private SensorManager sensorManager;
    private MapView map;
    private Polyline routeLine;
    private Marker selfMarker;
    private int routeRequest=0;
    private String tab="Home", mapTarget="";
    private TripPlanner.Plan currentPlan;
    private final List<TripPlanner.Plan> generatedPlans=new ArrayList<>();
    private final List<TripPlanner.Plan> alternatives=new ArrayList<>();
    private String budgetMode="Maksimalkan Budget";
    private Location currentLocation;
    private boolean tracking=false;
    private long trackStart=0,trackStartedAt=0,lastTrackMinutes=0;
    private float stepBase=-1, steps=0, totalDistance=0, heading=0, acceleration=0, rotation=0;
    private int routeFocus=0,routeNext=1;
    private TextView activityReadout, gpsReadout, plannerGpsReadout, statSteps, statDistance, statMinutes, routeKm, routeEta;
    private Spinner plannerOrigin;
    private ImageView photoPreview;
    private Bitmap selectedPhoto;
    private Uri cameraUri;
    private File cameraFile;
    private String photoResult="";private String photoPlaceId="";private VisionClient.Result photoVisionResult=null;private boolean photoBusy=false,photoAiReady=false;
    private String locationLabel="";
    private final Map<String,TextView> sensorValues=new HashMap<>();
    private final Handler gpsHandler=new Handler(Looper.getMainLooper());
    private boolean locating=false;
    private int locationGeneration=0;
    private final Runnable gpsTimeout=()->{locating=false;refreshGpsLabels();};
    private boolean hasLocationPermission(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    private boolean gpsEnabled(){try{return Build.VERSION.SDK_INT>=28?locationManager.isLocationEnabled():locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)||locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);}catch(Exception e){return false;}}
    private String gpsStatus(){if(!hasLocationPermission())return "Izin lokasi belum diberikan";if(!gpsEnabled())return "Lokasi perangkat nonaktif";if(locating)return "Mencari lokasi perangkat…";if(currentLocation==null)return "No device location yet. Refresh GPS or select a manual origin.";long age=Math.max(0,(SystemClock.elapsedRealtimeNanos()-currentLocation.getElapsedRealtimeNanos())/1000000000L);if(age>120)return "Lokasi lama ("+age+" dtk). Perbarui GPS.";return (locationLabel.isEmpty()?"Lokasi perangkat terdeteksi":locationLabel)+String.format(Locale.US,"\n%.5f, %.5f · ±%.0f m",currentLocation.getLatitude(),currentLocation.getLongitude(),currentLocation.getAccuracy())+(locationNearSurabaya()?"":"\nDi luar cakupan wisata Surabaya; pilih titik awal manual.")+(currentLocation.isFromMockProvider()?"\nLokasi simulasi perangkat":"");}

    private void refreshGpsLabels(){if(map!=null&&tab.equals("Explore")){if(currentLocation!=null&&hasLocationPermission()&&gpsEnabled()&&locationNearSurabaya()){if(selfMarker==null){selfMarker=new Marker(map);selfMarker.setIcon(pin(0xFF277FC6));selfMarker.setTitle("Lokasi saya");map.getOverlays().add(selfMarker);}selfMarker.setPosition(new GeoPoint(currentLocation.getLatitude(),currentLocation.getLongitude()));map.invalidate();}else if(selfMarker!=null){map.getOverlays().remove(selfMarker);selfMarker=null;map.invalidate();}}String status=gpsStatus();if(gpsReadout!=null)gpsReadout.setText(status);if(plannerGpsReadout!=null&&plannerOrigin!=null&&plannerOrigin.getSelectedItemPosition()==1)plannerGpsReadout.setText(status);}
    private void useCurrentLocation(){if(plannerOrigin!=null&&plannerOrigin.getSelectedItemPosition()!=1)plannerOrigin.setSelection(1);if(!hasLocationPermission()){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},12);return;}if(!gpsEnabled()){new AlertDialog.Builder(this).setTitle("Aktifkan lokasi").setMessage("Aktifkan lokasi perangkat, lalu tekan perbarui lokasi.").setPositiveButton("Pengaturan",(d,w)->startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))).setNegativeButton("Nanti",null).show();refreshGpsLabels();return;}locating=true;locationLabel="";currentLocation=null;locationGeneration++;gpsHandler.removeCallbacks(gpsTimeout);gpsHandler.postDelayed(gpsTimeout,20000);startLocation();refreshGpsLabels();}
    private void acceptLocation(Location location){if(location==null||SystemClock.elapsedRealtimeNanos()-location.getElapsedRealtimeNanos()>120000000000L)return;currentLocation=location;locating=false;gpsHandler.removeCallbacks(gpsTimeout);locationLabel="";refreshGpsLabels();final int generation=++locationGeneration;final double lat=location.getLatitude(),lon=location.getLongitude();new Thread(()->{try{
        List<Address> results=new Geocoder(this,new Locale("id","ID")).getFromLocation(lat,lon,1);if(results!=null&&!results.isEmpty()){String address=results.get(0).getAddressLine(0);runOnUiThread(()->{if(!isDestroyed()&&generation==locationGeneration&&address!=null){locationLabel=address;refreshGpsLabels();}});}}catch(Exception ignored){}},"Mlaku-geocoder").start();}


    @Override public void onCreate(Bundle b){super.onCreate(b);binding=ActivityMainBinding.inflate(getLayoutInflater());setContentView(binding.getRoot());WindowCompat.getInsetsController(getWindow(),binding.getRoot()).setAppearanceLightStatusBars(true);store=new TripStore(this);restoreGenerated();if(b!=null){String savedCamera=b.getString("cameraUri");if(savedCamera!=null)cameraUri=Uri.parse(savedCamera);String savedPath=b.getString("cameraFilePath");if(savedPath!=null&&!savedPath.isEmpty())cameraFile=new File(savedPath);}
        Configuration.getInstance().setUserAgentValue("Mlaku-StudentProject/1.0 (com.tripmind.app)");
        locationManager=(LocationManager)getSystemService(LOCATION_SERVICE);sensorManager=(SensorManager)getSystemService(SENSOR_SERVICE);
        show("Home");
        requestCorePermissions();}
    @Override protected void onSaveInstanceState(@NonNull Bundle out){if(cameraUri!=null)out.putString("cameraUri",cameraUri.toString());if(cameraFile!=null)out.putString("cameraFilePath",cameraFile.getAbsolutePath());super.onSaveInstanceState(out);}
    private void requestCorePermissions(){List<String> p=new ArrayList<>();
        if(!hasLocationPermission()){p.add(Manifest.permission.ACCESS_FINE_LOCATION);p.add(Manifest.permission.ACCESS_COARSE_LOCATION);}
        if(Build.VERSION.SDK_INT>=29 && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED)p.add(Manifest.permission.ACTIVITY_RECOGNITION);
        if(!p.isEmpty())requestPermissions(p.toArray(new String[0]),10);else startLocation();}
    @Override public void onRequestPermissionsResult(int code,@NonNull String[] perms,@NonNull int[] grants){super.onRequestPermissionsResult(code,perms,grants);if(code==10){startLocation();registerSensors();}else if(code==12){if(hasLocationPermission())useCurrentLocation();else refreshGpsLabels();}else if(code==11 && grants.length>0 && grants[0]==PackageManager.PERMISSION_GRANTED)openCamera();}
    @Override protected void onResume(){super.onResume();if(map!=null)map.onResume();registerSensors();startLocation();}
    @Override protected void onPause(){if(map!=null)map.onPause();sensorManager.unregisterListener(this);locationManager.removeUpdates(this);super.onPause();}
    @Override protected void onDestroy(){gpsHandler.removeCallbacksAndMessages(null);if(map!=null){map.onDetach();map=null;}io.shutdownNow();store.close();super.onDestroy();}
    private void startLocation(){if(!hasLocationPermission()||!gpsEnabled()){currentLocation=null;refreshGpsLabels();return;}
        locationManager.removeUpdates(this); Location best=null;
        for(String provider:new String[]{LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER}){try{if(!locationManager.isProviderEnabled(provider))continue;Location last=locationManager.getLastKnownLocation(provider);if(last!=null&&SystemClock.elapsedRealtimeNanos()-last.getElapsedRealtimeNanos()<120000000000L&&(best==null||last.getElapsedRealtimeNanos()>best.getElapsedRealtimeNanos()))best=last;locationManager.requestLocationUpdates(provider,4000,3,this, Looper.getMainLooper());if(locating&&Build.VERSION.SDK_INT>=30){locationManager.getCurrentLocation(provider,null,getMainExecutor(), fresh->{if(fresh!=null&&!isDestroyed())onLocationChanged(fresh);});}}catch(Exception ignored){}}
        if(best!=null&&(!locating||SystemClock.elapsedRealtimeNanos()-best.getElapsedRealtimeNanos()<15000000000L))acceptLocation(best);refreshGpsLabels();
    }
    private void registerSensors(){
        sensorManager.unregisterListener(this);
        for(int type:new int[]{Sensor.TYPE_STEP_COUNTER,Sensor.TYPE_STEP_DETECTOR,Sensor.TYPE_ACCELEROMETER,Sensor.TYPE_GYROSCOPE,Sensor.TYPE_MAGNETIC_FIELD}){
            if((type==Sensor.TYPE_STEP_COUNTER||type==Sensor.TYPE_STEP_DETECTOR)&&Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED)continue;Sensor s=sensorManager.getDefaultSensor(type);if(s!=null)sensorManager.registerListener(this,s,SensorManager.SENSOR_DELAY_UI);
        }
    }
    @Override public void onProviderEnabled(@NonNull String provider){startLocation();}
    @Override public void onProviderDisabled(@NonNull String provider){refreshGpsLabels();}
    @Override public void onLocationChanged(@NonNull Location location){if(currentLocation!=null&&SystemClock.elapsedRealtimeNanos()-currentLocation.getElapsedRealtimeNanos()<30000000000L&&currentLocation.hasAccuracy()&&location.hasAccuracy()&&location.getAccuracy()>Math.max(100,currentLocation.getAccuracy()*3))return;boolean changed=currentLocation==null||currentLocation.distanceTo(location)>100||locating; if(changed)acceptLocation(location);else{currentLocation=location;refreshGpsLabels();}
        if(tracking && location.hasAccuracy() && location.getAccuracy()<=40){GeoPoint p=new GeoPoint(location.getLatitude(),location.getLongitude());if(!track.isEmpty()){
            GeoPoint prev=track.get(track.size()-1);float[] d=new float[1];Location.distanceBetween(prev.getLatitude(),prev.getLongitude(),p.getLatitude(),p.getLongitude(),d);
            if(location.getAccuracy()<=40 && d[0]>=3 && d[0]<100)totalDistance+=d[0];}
            track.add(p);updateActivityReadout();}
    }
    @Override public void onSensorChanged(SensorEvent e){int t=e.sensor.getType();
        if(t==Sensor.TYPE_STEP_COUNTER){if(tracking){if(stepBase<0)stepBase=e.values[0];steps=Math.max(0,e.values[0]-stepBase);}}
        else if(t==Sensor.TYPE_STEP_DETECTOR && tracking && stepBase<0)steps+=e.values[0];
        else if(t==Sensor.TYPE_ACCELEROMETER)acceleration=(float)Math.sqrt(e.values[0]*e.values[0]+e.values[1]*e.values[1]+e.values[2]*e.values[2]);
        else if(t==Sensor.TYPE_GYROSCOPE)rotation=e.values[2];
        else if(t==Sensor.TYPE_MAGNETIC_FIELD)heading=(float)((Math.toDegrees(Math.atan2(e.values[1],e.values[0]))+360)%360);
        updateActivityReadout();
    }
    @Override public void onAccuracyChanged(Sensor s,int a){}
    private void updateSensor(String key,String value){TextView v=sensorValues.get(key);if(v!=null)v.setText(value);}
    private void updateActivityReadout(){if(!tab.equals("Activity"))return;refreshGpsLabels();updateSensor("Accelerometer",sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)==null?"Not available":String.format(Locale.US,"%.2f m/s²",acceleration));updateSensor("Gyroscope",sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)==null?"Not available":String.format(Locale.US,"%.2f rad/s",rotation));updateSensor("Magnetometer",sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)==null?"Not available":String.format(Locale.US,"%.0f° (indicative)",heading));if(activityReadout!=null && tab.equals("Activity"))activityReadout.setText(String.format(Locale.getDefault(),"%s steps  ·  %.2f km  ·  %d min",stepPermission()&&(sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)!=null||sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)!=null)?String.format(Locale.US,"%.0f",steps):"—",totalDistance/1000,tracking?(SystemClock.elapsedRealtime()-trackStart)/60000:lastTrackMinutes));}
    private void show(String next){
        try {
            binding.bottomNav.setVisibility(View.VISIBLE);tab=next;activityReadout=null;gpsReadout=null;plannerGpsReadout=null;plannerOrigin=null;sensorValues.clear();routeKm=null;routeEta=null;if(map!=null){map.onPause();map.onDetach();map=null;selfMarker=null;routeLine=null;routeRequest++;}binding.content.removeAllViews();binding.bottomNav.removeAllViews();
            switch(tab){case "Photo":showPhoto();break;case "Route":showRouteScreen();break;case "Explore":showExplore();break;case "Plan":showPlanner();break;case "Result":showResult();break;case "Trips":showTrips();break;case "Activity":showActivity();break;default:showHome();}
            nav();
        } catch(Exception e){
            Log.e("Mlaku", "Error in show(" + next + ")", e);
            toast("Error: " + e.getMessage());
            try { showHome(); } catch(Exception ignored){}
        }
    }
    private void nav(){String[] labels={"Home","Explore","Plan","Trips","Activity"};String[] icons={"home","search","plus","trips","activity"};
        for(int i=0;i<labels.length;i++){final String destination=labels[i];boolean selected=tab.equals(destination)||((tab.equals("Result")||tab.equals("Route"))&&destination.equals("Plan"));
            LinearLayout item=Ui.column(this);item.setGravity(Gravity.CENTER);item.setBackground(selected?Ui.shape(0xFFD8EBE0,20,this):null);
            item.addView(new MlakuIcon(this,icons[i],selected?Ui.TEAL:Ui.MUTED),Ui.lp(this,25,25));
            TextView label=Ui.text(this,labels[i],10,selected?Ui.TEAL:Ui.MUTED,selected);label.setGravity(Gravity.CENTER);item.addView(label);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,Ui.dp(this,64),1);p.setMargins(Ui.dp(this,4),0,Ui.dp(this,4),0);binding.bottomNav.addView(item,p);
            item.setOnClickListener(v->show(destination));}
    }
    private void setPage(LinearLayout page){binding.content.addView(Ui.scroll(this,page));}
    private void section(LinearLayout page,String title,String action,Runnable click){LinearLayout row=Ui.row(this);
        TextView t=Ui.text(this,title,18,Ui.INK,true);row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        if(action!=null){TextView a=Ui.text(this,action,12,Ui.TEAL,true);row.addView(a);a.setOnClickListener(v->click.run());}page.addView(row);}
    private void showHome(){
        LinearLayout page=Ui.page(this);
        page.addView(Ui.text(this,"MLAKU · SURABAYA",11,Ui.TEAL,true));
        page.addView(Ui.gap(this,7));
        page.addView(Ui.title(this,"Rencanakan harimu\nsesuai caramu."));
        page.addView(Ui.gap(this,7));
        page.addView(Ui.caption(this,"Pilih tempat, atur waktu dan anggaran, lalu ikuti rutenya."));
        page.addView(Ui.gap(this,20));
        FrameLayout hero=imageCard(R.drawable.surabaya_hero,225);
        LinearLayout overlay=Ui.column(this);
        overlay.setGravity(Gravity.BOTTOM);
        overlay.setPadding(Ui.dp(this,20),0,Ui.dp(this,20),Ui.dp(this,20));
        overlay.addView(Ui.text(this,"ITINERARY PLANNER",11,Ui.LIME,true));
        overlay.addView(Ui.gap(this,5));
        overlay.addView(Ui.text(this,"Satu hari di Surabaya,\nlebih terencana.",21,Ui.WHITE,true));
        overlay.addView(Ui.gap(this,7));
        overlay.addView(Ui.text(this,"Destinasi · jadwal · budget · rute",11,Ui.WHITE,false));
        hero.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        page.addView(hero);
        hero.setOnClickListener(v->show("Plan"));
        page.addView(Ui.gap(this,14));
        Button start=Ui.button(this,"Buat itinerary sekarang  →",true);
        page.addView(start,Ui.lp(this,-1,52));
        start.setOnClickListener(v->show("Plan"));
        page.addView(Ui.gap(this,26));
        section(page,"Cara kerjanya",null,null);
        page.addView(Ui.gap(this,10));
        LinearLayout steps=Ui.card(this);
        steps.addView(homeStep("1","Ceritakan rencanamu","Pilih tanggal, titik awal, dan aktivitas."));
        steps.addView(Ui.gap(this,14));
        steps.addView(homeStep("2","Atur anggaran","Sesuaikan jumlah orang dan budget."));
        steps.addView(Ui.gap(this,14));
        steps.addView(homeStep("3","Ikuti rute","Lihat urutan tujuan di peta."));
        page.addView(steps);
        page.addView(Ui.gap(this,24));
        int saved=store.all().size();
        section(page,"Lanjutkan perjalanan",null,null);
        page.addView(Ui.gap(this,10));
        page.addView(actionCard("trips",saved==0?"Belum ada trip tersimpan":saved+" trip tersimpan",saved==0?"Buat itinerary pertamamu":"Buka daftar rencana perjalanan",false,()->show(saved==0?"Plan":"Trips")));
        page.addView(Ui.gap(this,24));
        section(page,"Jelajahi Surabaya","Lihat peta",()->show("Explore"));
        page.addView(Ui.gap(this,12));
        HorizontalScrollView scroll=new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout destinations=Ui.row(this);
        addDestinationCard(destinations,R.drawable.tugu_pahlawan,"Tugu Pahlawan","Sejarah · Krembangan");
        addDestinationCard(destinations,R.drawable.surabaya_kuliner,"Kuliner Surabaya","Rasa lokal");
        scroll.addView(destinations);
        page.addView(scroll);
        setPage(page);
    }
    private LinearLayout homeStep(String number,String title,String subtitle){
        LinearLayout row=Ui.row(this);
        TextView badge=Ui.text(this,number,14,Ui.TEAL,true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.shape(Ui.LIME,18,this));
        row.addView(badge,Ui.lp(this,36,36));
        LinearLayout copy=Ui.column(this);
        copy.setPadding(Ui.dp(this,12),0,0,0);
        copy.addView(Ui.text(this,title,13,Ui.INK,true));
        copy.addView(Ui.text(this,subtitle,11,Ui.MUTED,false));
        row.addView(copy);
        return row;
    }

    private void addActionItem(LinearLayout parent,String label,String icon,Runnable click){
        LinearLayout item=Ui.card(this);item.setGravity(Gravity.CENTER);item.setPadding(Ui.dp(this,12),Ui.dp(this,14),Ui.dp(this,12),Ui.dp(this,14));
        TextView ic=Ui.text(this,icon,20,Ui.TEAL,true);ic.setGravity(Gravity.CENTER);item.addView(ic);
        item.addView(Ui.gap(this,6));
        TextView lbl=Ui.text(this,label,11,Ui.INK,true);lbl.setGravity(Gravity.CENTER);item.addView(lbl);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.rightMargin=Ui.dp(this,8);parent.addView(item,p);
        item.setOnClickListener(v->click.run());
    }

    private FrameLayout imageCard(int res,int height){FrameLayout f=new FrameLayout(this);f.setBackground(Ui.shape(Ui.TEAL,24,this));f.setClipToOutline(true);
        ImageView image=new ImageView(this);image.setImageResource(res);image.setScaleType(ImageView.ScaleType.CENTER_CROP);f.addView(image,new FrameLayout.LayoutParams(-1,-1));
        View shade=new View(this);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00000000,0x220D2927,0xEE092A2A}));f.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        f.setLayoutParams(Ui.lp(this,-1,height));return f;}
    private void addDestinationCard(LinearLayout parent,int image,String name,String detail){FrameLayout f=imageCard(image,185);
        LinearLayout.LayoutParams p=Ui.lp(this,175,185);p.rightMargin=Ui.dp(this,12);parent.addView(f,p);
        LinearLayout labels=Ui.column(this);labels.setGravity(Gravity.BOTTOM);labels.setPadding(Ui.dp(this,14),0,Ui.dp(this,14),Ui.dp(this,14));
        labels.addView(Ui.text(this,name,15,Ui.WHITE,true));labels.addView(Ui.text(this,detail,11,Ui.WHITE,false));f.addView(labels,new FrameLayout.LayoutParams(-1,-1));
        f.setOnClickListener(v->{mapTarget=name.equals("Tugu Pahlawan")?"tugu":"";show("Explore");});}

    private void showPlanner(){LinearLayout page=Ui.page(this);
        page.addView(Ui.text(this,"PLAN YOUR DAY",11,Ui.TEAL,true));page.addView(Ui.gap(this,7));page.addView(Ui.title(this,"Buat Itinerary"));page.addView(Ui.gap(this,7));page.addView(Ui.caption(this,"Isi kebutuhanmu, lalu Mlaku menyusun tujuan, jadwal, dan anggaran."));page.addView(Ui.gap(this,20));
        LinearLayout planIntro=Ui.card(this);planIntro.setBackground(Ui.shape(Ui.TEAL,24,this));planIntro.addView(Ui.text(this,"3 langkah menuju perjalananmu",16,Ui.WHITE,true));planIntro.addView(Ui.gap(this,7));planIntro.addView(Ui.text(this,"Titik awal  →  Tanggal  →  Preferensi & budget",12,Ui.LIME,false));page.addView(planIntro);page.addView(Ui.gap(this,22));
        LinearLayout form=Ui.card(this);Ui.addLabel(form,this,"What do you want to experience?");
        EditText prompt=Ui.input(this,"Contoh: Aku punya uang 300 include makan siang dan malam, aku sebaiknya ke mana?","");
        if(currentPlan!=null)prompt.setText(currentPlan.prompt);form.addView(prompt,Ui.lp(this,-1,94));form.addView(Ui.gap(this,16));
        Ui.addLabel(form,this,"Budget (Rp)");EditText budget=Ui.input(this,"300000","300000");if(currentPlan!=null)budget.setText(String.valueOf(currentPlan.options.inputBudget>0?currentPlan.options.inputBudget:currentPlan.budget));budget.setInputType(InputType.TYPE_CLASS_NUMBER);form.addView(budget,Ui.lp(this,-1,52));
        form.addView(Ui.gap(this,16));Ui.addLabel(form,this,"Number of Travelers");EditText people=Ui.input(this,"1","1");if(currentPlan!=null)people.setText(String.valueOf(currentPlan.people));people.setInputType(InputType.TYPE_CLASS_NUMBER);LinearLayout count=Ui.row(this);
        Button minus=Ui.button(this,"−",false),plus=Ui.button(this,"+",false);count.addView(minus,Ui.lp(this,48,46));count.addView(Ui.hgap(this,8));people.setGravity(Gravity.CENTER);count.addView(people,new LinearLayout.LayoutParams(0,Ui.dp(this,46),1));count.addView(Ui.hgap(this,8));count.addView(plus,Ui.lp(this,48,46));minus.setOnClickListener(v->{try{people.setText(String.valueOf(Math.max(1,Integer.parseInt(people.getText().toString())-1)));}catch(Exception e){people.setText("1");}});plus.setOnClickListener(v->{try{people.setText(String.valueOf(Math.min(100,Integer.parseInt(people.getText().toString())+1)));}catch(Exception e){people.setText("1");}});form.addView(count);form.addView(Ui.gap(this,16));Ui.addLabel(form,this,"Budget Type");
        Spinner budgetType=new Spinner(this);Ui.setSpinner(budgetType,this,Arrays.asList("Total group budget","Per person"));form.addView(budgetType,Ui.lp(this,-1,48));if(currentPlan!=null&&currentPlan.options.perPerson)budgetType.setSelection(1);form.addView(Ui.caption(this,"Per-person budget is multiplied by the traveler count."));TextView totalLabel=Ui.text(this,"",14,Ui.TEAL,true);form.addView(totalLabel);Runnable updateTotal=()->{try{long value=Long.parseLong(budget.getText().toString());long countValue=Long.parseLong(people.getText().toString());long amount=budgetType.getSelectedItemPosition()==1?Math.multiplyExact(value,countValue):value;totalLabel.setText(amount>0&&amount<=100000000&&countValue>0&&countValue<=100?"Group budget: "+TripPlanner.money((int)amount):"Enter a valid budget and traveler count");}catch(Exception e){totalLabel.setText("Enter a valid budget and traveler count");}};
        TextWatcher watcher=new TextWatcher(){public void beforeTextChanged(CharSequence text, int start, int count, int after){}public void onTextChanged(CharSequence text, int start, int before, int count){updateTotal.run();}public void afterTextChanged(Editable text){}};budget.addTextChangedListener(watcher);people.addTextChangedListener(watcher);budgetType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> parent){}public void onItemSelected(AdapterView<?> parent, View view, int pos, long id){updateTotal.run();}});updateTotal.run();
        form.addView(Ui.gap(this,14));CheckBox lunch=new CheckBox(this);lunch.setText("Include Lunch");lunch.setChecked(currentPlan==null||currentPlan.options.lunch);lunch.setTextColor(Ui.INK);lunch.setTypeface(Ui.getFont(this,false));form.addView(lunch);
        CheckBox dinner=new CheckBox(this);dinner.setText("Include Dinner");dinner.setChecked(currentPlan==null||currentPlan.options.dinner);dinner.setTextColor(Ui.INK);dinner.setTypeface(Ui.getFont(this,false));form.addView(dinner);
        form.addView(Ui.gap(this,12));Ui.addLabel(form,this,"Travel Categories (multiple allowed)");
        form.addView(Ui.caption(this,"Leave empty for prompt-based recommendations. Selected categories are prioritized as requirements."));
        final TripSchedule.Options prior=currentPlan==null?new TripSchedule.Options():currentPlan.options;final String[] selectedDate={prior.date.isEmpty()?new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date()):prior.date};
        final List<CheckBox> categoryChecks=new ArrayList<>();
        LinearLayout categoryRow=null;int catIndex=0;for(String category:TripSchedule.CATEGORIES){if(catIndex++%2==0){categoryRow=Ui.row(this);form.addView(categoryRow);}CheckBox cb=new CheckBox(this);cb.setText(category);cb.setTypeface(Ui.getFont(this,false));cb.setTextSize(12);cb.setTextColor(Ui.INK);cb.setButtonDrawable(null);cb.setGravity(Gravity.CENTER);cb.setPadding(Ui.dp(this,4),0,Ui.dp(this,4),0);cb.setChecked(prior.categories.contains(category));cb.setBackground(Ui.shape(cb.isChecked()?0xFFDFF2C7:0xFFF1F3EE,18,this));cb.setOnCheckedChangeListener((button,checked)->{cb.setBackground(Ui.shape(checked?0xFFDFF2C7:0xFFF1F3EE,18,this));cb.setTextColor(checked?Ui.TEAL:Ui.INK);});LinearLayout.LayoutParams chipLp=new LinearLayout.LayoutParams(0,Ui.dp(this,42),1);chipLp.setMargins(Ui.dp(this,3),Ui.dp(this,3),Ui.dp(this,3),Ui.dp(this,3));categoryRow.addView(cb,chipLp);categoryChecks.add(cb);}
        Ui.addLabel(form,this,"Start and End Time (HH:mm)");
        LinearLayout hours=Ui.row(this);EditText start=Ui.input(this,"09:00",TripSchedule.clock(prior.start));EditText end=Ui.input(this,"21:00",TripSchedule.clock(prior.end));hours.addView(start,new LinearLayout.LayoutParams(0,Ui.dp(this,52),1));hours.addView(Ui.hgap(this,8));hours.addView(end,new LinearLayout.LayoutParams(0,Ui.dp(this,52),1));form.addView(hours);
        LinearLayout locationCard=Ui.card(this);Ui.addLabel(locationCard,this,"Starting Location");
        Spinner origin=new Spinner(this);List<String> originNames=new ArrayList<>();originNames.add("Pusat Surabaya (asumsi)");originNames.add("GPS saat ini");originNames.add("Saved starting point");originNames.add("Manual coordinates");for(TripPlanner.Place place:TripPlanner.PLACES)originNames.add(place.name);Ui.setSpinner(origin,this,originNames);int oi=originNames.indexOf(prior.origin);if(currentPlan!=null&&("GPS saat ini".equals(prior.origin)||oi<0))oi=2;origin.setSelection(Math.max(0,oi));locationCard.addView(origin,Ui.lp(this,-1,48));EditText manualLat=Ui.input(this,"Latitude",String.valueOf(prior.lat)),manualLon=Ui.input(this,"Longitude",String.valueOf(prior.lon));manualLat.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);manualLon.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);LinearLayout coordsRow=Ui.row(this);coordsRow.addView(manualLat,new LinearLayout.LayoutParams(0,Ui.dp(this,52),1));coordsRow.addView(Ui.hgap(this,8));coordsRow.addView(manualLon,new LinearLayout.LayoutParams(0,Ui.dp(this,52),1));locationCard.addView(coordsRow);coordsRow.setVisibility(origin.getSelectedItemPosition()==3?View.VISIBLE:View.GONE);plannerOrigin=origin;plannerGpsReadout=Ui.caption(this,origin.getSelectedItemPosition()==1?gpsStatus():"Titik awal mengikuti pilihan di atas. GPS opsional.");locationCard.addView(plannerGpsReadout);locationCard.addView(Ui.gap(this,16));
        Button gpsButton=Ui.button(this,"◎ Use Current Location / Refresh",false);locationCard.addView(gpsButton,Ui.lp(this,-1,48));locationCard.addView(Ui.gap(this,10));gpsButton.setOnClickListener(v->useCurrentLocation());Button pickOrigin=Ui.button(this,"Choose Point on Map",false);locationCard.addView(pickOrigin,Ui.lp(this,-1,48));locationCard.addView(Ui.gap(this,10));pickOrigin.setOnClickListener(v->chooseOriginOnMap(manualLat,manualLon,origin));Button searchOrigin=Ui.button(this,"Search Address",false);locationCard.addView(searchOrigin,Ui.lp(this,-1,48));searchOrigin.setOnClickListener(v->searchOriginAddress(manualLat,manualLon,origin));origin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> parent){}public void onItemSelected(AdapterView<?> parent, View view, int pos, long id){coordsRow.setVisibility(pos==3?View.VISIBLE:View.GONE);plannerGpsReadout.setText(pos==1?gpsStatus():pos==3?"Masukkan koordinat di sekitar Surabaya.":"Titik awal mengikuti pilihan di atas. GPS opsional.");if(pos==1&&!locationNearSurabaya()&&!locating&&hasLocationPermission()&&gpsEnabled())useCurrentLocation();}});
        Ui.addLabel(form,this,"Transportation");
        Spinner transport=new Spinner(this);Ui.setSpinner(transport,this,Arrays.asList(TripSchedule.TRANSPORT));transport.setSelection(Math.max(0, Arrays.asList(TripSchedule.TRANSPORT).indexOf(prior.transport)));form.addView(transport,Ui.lp(this,-1,48));
        Supplier<TripSchedule.Options> options=()->{TripSchedule.Options o=new TripSchedule.Options();o.date=selectedDate[0];o.perPerson=budgetType.getSelectedItemPosition()==1;o.inputBudget=Integer.parseInt(budget.getText().toString().trim());o.lunch=lunch.isChecked();o.dinner=dinner.isChecked();for(CheckBox cb:categoryChecks)if(cb.isChecked())o.categories.add(cb.getText().toString());if(o.categories.isEmpty())o.categories.addAll(TripSchedule.infer(prompt.getText().toString()).categories);o.start=TripSchedule.parse(start.getText().toString());o.end=TripSchedule.parse(end.getText().toString());if(o.end<=o.start)throw new IllegalArgumentException("Jam selesai harus setelah jam mulai.");o.transport=transport.getSelectedItem().toString();int idx=origin.getSelectedItemPosition();o.origin=originNames.get(idx);if(idx==1){if(!hasLocationPermission()||!gpsEnabled()||!locationNearSurabaya())throw new IllegalArgumentException(gpsStatus());o.lat=currentLocation.getLatitude();o.lon=currentLocation.getLongitude();o.origin=locationLabel.isEmpty()?"GPS device (saved at planning time)":locationLabel;}else if(idx==2){o.origin=prior.origin;o.lat=prior.lat;o.lon=prior.lon;}else if(idx==3){o.lat=Double.parseDouble(manualLat.getText().toString());o.lon=Double.parseDouble(manualLon.getText().toString());if(!Double.isFinite(o.lat)||!Double.isFinite(o.lon)||o.lat< -7.55||o.lat> -7.05||o.lon<112.50||o.lon>113.0)throw new IllegalArgumentException("Choose coordinates near Surabaya.");o.origin="Manual coordinates";}else if(idx>=4){TripPlanner.Place place=TripPlanner.PLACES.get(idx-4);o.lat=place.lat;o.lon=place.lon;}return o;};
        Ui.addLabel(form,this,"Budget Mode");
        Spinner mode=new Spinner(this);String[] modes={"Maksimalkan Budget","Seimbang","Hemat"};
        Ui.setSpinner(mode,this,Arrays.asList(modes));
        if(currentPlan!=null)budgetMode=currentPlan.mode;mode.setSelection(budgetMode.equals("Hemat")?2:budgetMode.equals("Seimbang")?1:0);form.addView(mode,Ui.lp(this,-1,48));
        Button readPrompt=Ui.button(this,"Extract Budget from Request",false);form.addView(Ui.gap(this,16));form.addView(readPrompt,Ui.lp(this,-1,44));form.addView(Ui.gap(this,8));form.addView(Ui.caption(this,"Form inputs are the final settings for budget, travelers and meals."));
        readPrompt.setOnClickListener(v->{try{int b=TripPlanner.parseBudget(prompt.getText().toString(),Integer.parseInt(budget.getText().toString().trim()));budget.setText(String.valueOf(b));toast("Budget diisi dari cerita jika ditemukan.");}catch(Exception e){toast("Isi angka budget yang valid.");}});
        section(page,"01  Titik awal",null,null);page.addView(Ui.gap(this,10));page.addView(locationCard);page.addView(Ui.gap(this,22));LinearLayout dateCard=Ui.card(this);Ui.addLabel(dateCard,this,"Travel Date");final Calendar day= Calendar.getInstance();try{Date initial=new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(selectedDate[0]);if(initial!=null)day.setTime(initial);}catch(Exception ignored){}
        Button dateButton=Ui.button(this,selectedDate[0],false);dateCard.addView(dateButton,Ui.lp(this,-1,44));dateButton.setOnClickListener(v->new DatePickerDialog(this,(picker, y, m, d)->{selectedDate[0]=String.format(Locale.US,"%04d-%02d-%02d",y,m+1,d);dateButton.setText(selectedDate[0]);},day.get(Calendar.YEAR),day.get(Calendar.MONTH),day.get(Calendar.DAY_OF_MONTH)).show());section(page,"02  Tanggal perjalanan",null,null);page.addView(Ui.gap(this,10));page.addView(dateCard);page.addView(Ui.gap(this,22));section(page,"03  Preferensi & budget",null,null);page.addView(Ui.gap(this,10));page.addView(form);page.addView(Ui.gap(this,20));
        Button create=Ui.button(this,"Generate Itinerary",true);page.addView(create,Ui.lp(this,-1,52));
        create.setOnClickListener(v->{try{int b=Integer.parseInt(budget.getText().toString().trim()),n=Integer.parseInt(people.getText().toString().trim());if(budgetType.getSelectedItemPosition()==1)b=Math.multiplyExact(b,n);
            budgetMode=mode.getSelectedItem().toString();generatePlans(prompt.getText().toString(),b,n,lunch.isChecked(),dinner.isChecked(),null,budgetMode,options.get());}
            catch(Exception e){toast(e.getMessage()==null?"Periksa budget, peserta, jam dan lokasi.":e.getMessage());}});
        page.addView(Ui.gap(this,10));
        Button ai=Ui.button(this,"Optimize with AI ✦",false);page.addView(ai,Ui.lp(this,-1,50));
        ai.setOnClickListener(v->{try{int b=Integer.parseInt(budget.getText().toString().trim()),n=Integer.parseInt(people.getText().toString().trim());if(budgetType.getSelectedItemPosition()==1)b=Math.multiplyExact(b,n);
            if(b<=0||n<=0||b>100000000||n>100){toast("Budget atau peserta di luar batas.");return;}final int totalBudget=b;final TripSchedule.Options selectedOptions=options.get();final String request=prompt.getText().toString();final boolean includeLunch=lunch.isChecked(),includeDinner=dinner.isChecked();final String chosenMode=mode.getSelectedItem().toString();ai.setEnabled(false);create.setEnabled(false);ai.setText("AI is crafting your trip...");
            AiClient.generate(getBackendUrl(),request+"\nCategories: "+selectedOptions.categories+"; Date: "+selectedOptions.date+"; Hours: "+TripSchedule.clock(selectedOptions.start)+"–"+TripSchedule.clock(selectedOptions.end)+"; Transport: "+selectedOptions.transport+"; Lunch: "+includeLunch+"; Dinner: "+includeDinner+"; Budget mode: "+chosenMode,b,n,(ids,insight,error)->runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||!tab.equals("Plan")||!ai.isAttachedToWindow())return;create.setEnabled(true);ai.setEnabled(true);ai.setText("Optimize with AI ✦");if(error!=null)toast("AI belum tersedia, memakai perencana lokal.");
                budgetMode=chosenMode;generatePlans(request,totalBudget,n,includeLunch,includeDinner,error==null?ids:null,chosenMode,selectedOptions);}));
            }catch(Exception e){toast(e.getMessage()==null?"Periksa input perjalanan.":e.getMessage());}});
        page.addView(Ui.gap(this,11));page.addView(Ui.caption(this,"Catalog prices are estimates. AI requires an active backend (Activity → Advanced Settings)."));
        setPage(page);
    }
    private void chooseOriginOnMap(EditText lat, EditText lon, Spinner origin){
        LinearLayout content=Ui.column(this);content.addView(Ui.caption(this,"Drag the map until the center pin is on your starting point. © OpenStreetMap contributors"));FrameLayout frame=new FrameLayout(this);content.addView(frame,Ui.lp(this,-1,300));MapView picker=new MapView(this);picker.setTileSource(new XYTileSource("OpenStreetMap",0,19,256,".png",new String[]{"https://tile.openstreetmap.org/"}));picker.setMultiTouchControls(true);double a=-7.2575,b=112.7521;try{a=Double.parseDouble(lat.getText().toString());b=Double.parseDouble(lon.getText().toString());}catch(Exception ignored){}if(!Double.isFinite(a)||!Double.isFinite(b)||Math.abs(a)>90||Math.abs(b)>180){a=-7.2575;b=112.7521;}picker.getController().setZoom(14.0);picker.getController().setCenter(new GeoPoint(a,b));frame.addView(picker,new FrameLayout.LayoutParams(-1,-1));ImageView pinView=new ImageView(this);pinView.setImageDrawable(pin(Ui.TEAL));FrameLayout.LayoutParams center=new FrameLayout.LayoutParams(Ui.dp(this,32),Ui.dp(this,44),Gravity.CENTER);pinView.setTranslationY(-Ui.dp(this,22));frame.addView(pinView,center);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Starting Point").setView(content).setNegativeButton("Cancel",null).setPositiveButton("Use Point",(d,w)->{
            IGeoPoint point=picker.getMapCenter();lat.setText(String.format(Locale.US,"%.6f",point.getLatitude()));lon.setText(String.format(Locale.US,"%.6f",point.getLongitude()));origin.setSelection(3);}).create();dialog.setOnDismissListener(d->{picker.onPause();picker.onDetach();});dialog.show();picker.onResume();
    }
    private void searchOriginAddress(EditText lat, EditText lon, Spinner origin){EditText query=Ui.input(this,"e.g. ITS Sukolilo"," ");new AlertDialog.Builder(this).setTitle("Find Address in Surabaya").setView(query).setNegativeButton("Cancel",null).setPositiveButton("Search",(d, w)->{String q=query.getText().toString().trim();if(q.isEmpty()){toast("Enter an address.");return;}if(!Geocoder.isPresent()){toast("Geocoding unavailable. Use a map point or coordinates.");return;}toast("Searching address...");io.execute(()->{try{List<Address> matches=new Geocoder(this,new Locale("id","ID")).getFromLocationName(q+", Surabaya, Indonesia",5,-7.55,112.50,-7.05,113.0);runOnUiThread(()->{if(isDestroyed()||!lat.isAttachedToWindow())return;if(matches==null||matches.isEmpty()){toast("Address not found. Choose a map point instead.");return;}String[] labels=new String[matches.size()];for(int i = 0; i<labels.length; i++){
        Address address=matches.get(i);labels[i]=address.getAddressLine(0)==null?String.format(Locale.US,"%.6f, %.6f",address.getLatitude(),address.getLongitude()):address.getAddressLine(0);}new AlertDialog.Builder(this).setTitle("Select matching address").setItems(labels,(dialog, index)->{
        Address address=matches.get(index);lat.setText(String.format(Locale.US,"%.6f",address.getLatitude()));lon.setText(String.format(Locale.US,"%.6f",address.getLongitude()));origin.setSelection(3);}).setNegativeButton("Cancel",null).show();});}catch(Exception e){runOnUiThread(()->{if(!isDestroyed())toast("Address search unavailable. Choose a map point or coordinates.");});}});}).show();}
    private void restoreGenerated(){try{JSONArray arr=new JSONArray(getSharedPreferences("planner_history",MODE_PRIVATE).getString("plans","[]"));for(int i=0;i<arr.length();i++)generatedPlans.add(TripPlanner.Plan.fromJson(arr.getJSONObject(i)));}catch(Exception ignored){}}
    private void rememberPlan(TripPlanner.Plan p){if(!p.stops.isEmpty()){try{generatedPlans.add(TripPlanner.Plan.fromJson(p.toJson()));while(generatedPlans.size()>40)generatedPlans.remove(0);JSONArray arr=new JSONArray();for(TripPlanner.Plan old:generatedPlans)arr.put(old.toJson());getSharedPreferences("planner_history",MODE_PRIVATE).edit().putString("plans",arr.toString()).apply();}catch(Exception ignored){}}}
    private List<TripPlanner.Plan> recentPlans(){List<TripPlanner.Plan> h=new ArrayList<>(generatedPlans);h.addAll(store.all());return h;}
    private void generatePlans(String prompt,int b,int n,boolean lunch,boolean dinner,List<String> ids,String mode,TripSchedule.Options options){
        if(b<=0||b>100000000||n<=0||n>100){toast("Budget atau peserta di luar batas.");return;}
        final List<TripPlanner.Plan> h=recentPlans();
        AlertDialog loading=new AlertDialog.Builder(this).setTitle("Menyusun itinerary").setMessage("Mencari kombinasi destinasi dan anggaran yang sesuai...").setCancelable(false).create();loading.show();
        io.execute(()->{try{TripPlanner.Plan primary=TripPlanner.make(prompt,b,n,lunch,dinner,ids,mode,h,options);List<TripPlanner.Plan> result=new ArrayList<>();h.add(primary);
            if(primary.stops.isEmpty()&&options.categories.size()>0){TripSchedule.Options relaxed=TripSchedule.Options.fromJson(options.toJson());relaxed.categories.clear();TripPlanner.Plan fallback=TripPlanner.make(prompt,b,n,lunch,dinner,null,"Hemat",h,relaxed);if(!fallback.stops.isEmpty()){fallback.insight="Alternatif hemat: kategori awal tidak semuanya terpenuhi. Waktu, makan, peserta dan batas budget tetap dipertahankan. "+fallback.insight;result.add(fallback);}}
            if(!primary.stops.isEmpty())for(String other:new String[]{"Hemat","Seimbang","Maksimalkan Budget"})if(!other.equals(mode)){TripPlanner.Plan alt=TripPlanner.make(prompt,b,n,lunch,dinner,ids,other,h,options);boolean duplicate=false;for(TripPlanner.Plan old:result)if(TripPlanner.signature(old).equals(TripPlanner.signature(alt)))duplicate=true;if(!alt.stops.isEmpty()&&!duplicate&&!TripPlanner.signature(alt).equals(TripPlanner.signature(primary))){result.add(alt);h.add(alt);}}
            runOnUiThread(()->{if(isFinishing()||isDestroyed())return;loading.dismiss();alternatives.clear();alternatives.addAll(result);currentPlan=primary;rememberPlan(primary);for(TripPlanner.Plan alt:result)rememberPlan(alt);show("Result");});
        }catch(Exception e){runOnUiThread(()->{if(isFinishing()||isDestroyed())return;loading.dismiss();toast("Rencana gagal dibuat. Periksa input.");});}});
    }
    private void regenerate(TripPlanner.Plan p,String mode){generatePlans(p.prompt,p.budget,p.people,p.options.lunch,p.options.dinner,null,mode,p.options);}
    private void changeStop(TripPlanner.Plan plan,TripPlanner.Stop stop){List<TripPlanner.Place> choices=TripPlanner.replacements(plan,stop);if(choices.isEmpty()){toast("Belum ada alternatif dalam budget.");return;}
        String[] names=new String[choices.size()];for(int i=0;i<choices.size();i++){TripPlanner.Place place=choices.get(i);names[i]=place.name+" · "+TripPlanner.money(place.estimatedPrice*plan.people)+" (est.)";}
        new AlertDialog.Builder(this).setTitle(TripPlanner.meal(stop)?"Ganti tempat makan":"Ganti destinasi").setItems(names,(dialog,index)->{TripPlanner.replace(plan,stop,choices.get(index));rememberPlan(plan);show("Result");}).setNegativeButton("Batal",null).show();
    }
    private void addStop(TripPlanner.Plan plan){List<TripPlanner.Place> choices=TripPlanner.additions(plan);if(choices.isEmpty()){toast("Tidak ada slot atau budget tambahan.");return;}String[] names=new String[choices.size()];for(int i=0;i<choices.size();i++)names[i]=choices.get(i).name+" · "+TripPlanner.money(choices.get(i).estimatedPrice*plan.people);new AlertDialog.Builder(this).setTitle("Tambah destinasi").setItems(names,(d,i)->{TripPlanner.add(plan,choices.get(i));rememberPlan(plan);show("Result");}).setNegativeButton("Batal",null).show();}
    private void showResult(){
        LinearLayout page=Ui.page(this);
        page.addView(Ui.text(this,"✦  MLAKU ITINERARY",11,Ui.TEAL,true));
        page.addView(Ui.gap(this,6));
        page.addView(Ui.title(this,"Your Custom Itinerary"));
        page.addView(Ui.gap(this,6));
        page.addView(Ui.caption(this,"Rute, jadwal, dan anggaran perjalananmu."));
        page.addView(Ui.gap(this,20));
        if(currentPlan!=null){
            renderPlan(page,currentPlan);
            boolean hasAlternatives=false;
            for(TripPlanner.Plan alt:alternatives)if(alt!=currentPlan)hasAlternatives=true;
            if(hasAlternatives){
                page.addView(Ui.gap(this,24));
                section(page,"Pilihan rencana lain",null,null);
                page.addView(Ui.gap(this,10));
                for(TripPlanner.Plan alt:alternatives){
                    if(alt==currentPlan)continue;
                    page.addView(actionCard("trips",alt.mode+" · "+TripPlanner.money(alt.total),alt.insight,false,()->{currentPlan=alt;show("Result");}));
                    page.addView(Ui.gap(this,10));
                }
            }
        }
        setPage(page);
    }
    private LinearLayout actionCard(String icon,String title,String subtitle,boolean featured,Runnable click){
        LinearLayout card=Ui.row(this);
        card.setPadding(Ui.dp(this,16),Ui.dp(this,16),Ui.dp(this,14),Ui.dp(this,16));
        card.setBackground(featured?Ui.shape(Ui.TEAL,20,this):Ui.stroke(Ui.WHITE,0xFFE4ECE5,20,this));
        card.setElevation(Ui.dp(this,2));
        int textColor=featured?Ui.WHITE:Ui.INK;
        int iconColor=featured?Ui.LIME:Ui.TEAL;
        FrameLayout iconBox=new FrameLayout(this);
        iconBox.setBackground(Ui.shape(featured?0xFF527A69:0xFFEAF6DD,14,this));
        MlakuIcon iconView=new MlakuIcon(this,icon,iconColor);
        FrameLayout.LayoutParams iconParams=new FrameLayout.LayoutParams(Ui.dp(this,25),Ui.dp(this,25),Gravity.CENTER);
        iconBox.addView(iconView,iconParams);
        card.addView(iconBox,Ui.lp(this,46,46));
        LinearLayout copy=Ui.column(this);
        copy.setPadding(Ui.dp(this,14),0,Ui.dp(this,8),0);
        copy.addView(Ui.text(this,title,14,textColor,true));
        if(subtitle!=null&&!subtitle.isEmpty()){
            copy.addView(Ui.gap(this,3));
            copy.addView(Ui.text(this,subtitle,11,featured?0xFFE4F1E8:Ui.MUTED,false));
        }
        card.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
        card.addView(Ui.text(this,"›",26,featured?Ui.LIME:Ui.TEAL,false));
        card.setOnClickListener(v->click.run());
        card.setContentDescription(title);
        return card;
    }
    private void renderPlan(LinearLayout page,TripPlanner.Plan p){section(page,"Trip Overview",null,null);page.addView(Ui.gap(this,12));
        LinearLayout summary=Ui.card(this);summary.setBackground(Ui.shape(Ui.TEAL,24,this));
        summary.addView(Ui.text(this,p.source.toUpperCase(Locale.ROOT),11,Ui.LIME,true));summary.addView(Ui.gap(this,6));
        summary.addView(Ui.text(this,p.title,22,Ui.WHITE,true));summary.addView(Ui.text(this,p.options.date+" · "+p.people+" travelers · "+p.options.origin,12,Ui.WHITE,false));summary.addView(Ui.gap(this,14));
        summary.addView(Ui.text(this,TripPlanner.money(p.total)+" / "+TripPlanner.money(p.budget),20,Ui.WHITE,true));
        summary.addView(Ui.text(this,(p.total<=p.budget?"Remaining budget "+TripPlanner.money(p.budget-p.total):"Exceeds budget "+TripPlanner.money(p.total-p.budget)),13,Ui.LIME,true));page.addView(summary);
        page.addView(Ui.gap(this,16));LinearLayout cost=Ui.card(this);cost.addView(Ui.text(this,"Cost Breakdown",16,Ui.INK,true));cost.addView(Ui.gap(this,12));
        costRow(cost,"Tickets",p.tickets);int lunchCost=0,dinnerCost=0;for(TripPlanner.Stop stop:p.stops){if(stop.detail.startsWith("Makan siang"))lunchCost+=stop.cost;if(stop.detail.startsWith("Makan malam"))dinnerCost+=stop.cost;}costRow(cost,"Lunch",lunchCost);costRow(cost,"Dinner",dinnerCost);costRow(cost,"Transport",p.transport);costRow(cost,"Optional shopping",p.shoppingAllowance);costRow(cost,"Reserve (not spent)",p.reserve);costRow(cost,"Estimated spending",p.tickets+p.food+p.transport);costRow(cost,"Unallocated budget",Math.max(0,p.budget-p.total));
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(Math.max(1,p.budget));progress.setProgress(p.total);cost.addView(progress);cost.addView(Ui.caption(this,String.format(Locale.US,"%.0f%% allocated (includes reserve and optional shopping)",100.0*p.total/Math.max(1,p.budget))));
        page.addView(Ui.gap(this,16));if(p.stops.isEmpty()){LinearLayout warning=Ui.card(this);warning.addView(Ui.text(this,p.insight,14,Ui.INK,false));page.addView(warning);return;}
        section(page,"Timeline",null,null);
        page.addView(Ui.gap(this,12));
        int visitIndex=0;
        for(TripPlanner.Stop stop:p.stops){
            LinearLayout item=Ui.card(this);
            LinearLayout heading=Ui.row(this);
            TextView number=Ui.text(this,String.valueOf(++visitIndex),14,Ui.TEAL,true);
            number.setGravity(Gravity.CENTER);
            number.setBackground(Ui.shape(Ui.LIME,20,this));
            heading.addView(number,Ui.lp(this,38,38));
            TextView title=Ui.text(this,stop.title,15,Ui.INK,true);
            LinearLayout.LayoutParams titleParams=new LinearLayout.LayoutParams(0,-2,1);
            titleParams.leftMargin=Ui.dp(this,12);
            heading.addView(title,titleParams);
            item.addView(heading);
            item.addView(Ui.gap(this,12));
            item.addView(Ui.text(this,stop.time+" – "+stop.endTime+"  ·  "+stop.durationMinutes+" min",12,Ui.TEAL,true));
            item.addView(Ui.gap(this,6));
            item.addView(Ui.caption(this,stop.detail+" · "+TripSchedule.activity(stop)));
            item.addView(Ui.gap(this,10));
            LinearLayout footer=Ui.row(this);
            footer.addView(Ui.caption(this,"Transfer "+stop.travelMinutes+" min"),new LinearLayout.LayoutParams(0,-2,1));
            footer.addView(Ui.text(this,TripPlanner.money(stop.cost),13,Ui.INK,true));
            item.addView(footer);
            page.addView(item);
            item.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(stop.title).setItems(new String[]{"Replace stop","Remove stop"},(d,i)->{if(i==0)changeStop(p,stop);else if(TripPlanner.remove(p,stop)){rememberPlan(p);show("Result");}else toast("Cannot remove required meal, category or last destination.");}).show());
            page.addView(Ui.gap(this,12));
        }
        page.addView(Ui.gap(this,10));page.addView(cost);
        TextView note=Ui.caption(this,p.insight);Ui.addText(page,note,8,this);page.addView(Ui.gap(this,16));
        section(page,"Lihat perjalanan",null,null);
        page.addView(Ui.gap(this,10));
        page.addView(actionCard("pin","Lihat peta rute","Titik tujuan, jarak, dan arah perjalanan",true,()->show("Route")));
        page.addView(Ui.gap(this,10));
        page.addView(actionCard("activity","Mulai perjalanan","Lihat aktivitas dan pelacakan",false,()->show("Activity")));
        page.addView(Ui.gap(this,24));
        section(page,"Ubah rencana",null,null);
        page.addView(Ui.gap(this,10));
        page.addView(actionCard("plus","Tambah destinasi","Sisipkan tujuan sesuai waktu dan anggaran",false,()->addStop(p)));
        page.addView(Ui.gap(this,10));
        page.addView(actionCard("trips","Buat alternatif","Cari susunan tujuan yang berbeda",false,()->regenerate(p,p.mode)));
        page.addView(Ui.gap(this,10));
        page.addView(actionCard("clock","Optimalkan anggaran","Susun ulang rencana berdasarkan budget",false,()->regenerate(p,"Maksimalkan Budget")));
        page.addView(Ui.gap(this,24));
        LinearLayout saveCard=Ui.card(this);
        saveCard.addView(Ui.text(this,"Simpan rencana ini",16,Ui.INK,true));
        saveCard.addView(Ui.gap(this,5));
        saveCard.addView(Ui.caption(this,"Akses lagi kapan saja dari tab Trips."));
        saveCard.addView(Ui.gap(this,14));
        Button save=Ui.button(this,"Simpan perjalanan",true);
        saveCard.addView(save,Ui.lp(this,-1,50));
        save.setOnClickListener(v->{if(store.save(p)){toast("Trip saved successfully.");show("Trips");}else toast("Unable to save trip.");});
        page.addView(saveCard);
        page.addView(Ui.gap(this,14));
        TextView again=Ui.text(this,"Buat rencana baru",13,Ui.TEAL,true);
        again.setGravity(Gravity.CENTER);
        again.setPadding(0,Ui.dp(this,8),0,Ui.dp(this,8));
        page.addView(again);
        again.setOnClickListener(v->show("Plan"));
    }
    private void costRow(LinearLayout box,String label,int amount){LinearLayout row=Ui.row(this);TextView l=Ui.caption(this,label);row.addView(l,new LinearLayout.LayoutParams(0,-2,1));row.addView(Ui.text(this,TripPlanner.money(amount),13,Ui.INK,true));box.addView(row);box.addView(Ui.gap(this,10));}
    private void showTrips(){LinearLayout page=Ui.page(this);page.addView(Ui.text(this,"YOUR PLANS",11,Ui.TEAL,true));page.addView(Ui.gap(this,7));page.addView(Ui.title(this,"Perjalanan Tersimpan"));page.addView(Ui.gap(this,6));page.addView(Ui.caption(this,"Buka kembali itinerary dan lanjutkan dari rencana yang sudah dibuat."));page.addView(Ui.gap(this,20));
        List<TripPlanner.Plan> plans=store.all();
        if(plans.isEmpty()){
            LinearLayout empty=Ui.card(this);
            empty.setGravity(Gravity.CENTER);
            empty.addView(new MlakuIcon(this,"trips",Ui.TEAL),Ui.lp(this,48,48));
            empty.addView(Ui.gap(this,14));
            TextView title=Ui.text(this,"Perjalanan pertamamu dimulai di sini",17,Ui.INK,true);title.setGravity(Gravity.CENTER);empty.addView(title);
            empty.addView(Ui.gap(this,7));
            TextView description=Ui.caption(this,"Buat itinerary dengan tujuan, waktu, dan anggaran pilihanmu. Simpan hasilnya untuk dibuka lagi.");
            description.setGravity(Gravity.CENTER);empty.addView(description);
            empty.addView(Ui.gap(this,18));
            Button start=Ui.button(this,"Buat itinerary",true);empty.addView(start,Ui.lp(this,-1,50));start.setOnClickListener(v->show("Plan"));
            page.addView(empty);
        }else{
            LinearLayout overview=Ui.card(this);overview.setBackground(Ui.shape(Ui.TEAL,24,this));
            overview.addView(Ui.text(this,plans.size()+" itinerary tersimpan",20,Ui.WHITE,true));
            overview.addView(Ui.gap(this,5));overview.addView(Ui.text(this,"Buka rencana dan lihat kembali rutenya.",12,0xFFE5F3EA,false));
            page.addView(overview);page.addView(Ui.gap(this,16));
            page.addView(actionCard("plus","Buat itinerary baru","Susun tujuan berikutnya",false,()->show("Plan")));
            page.addView(Ui.gap(this,24));section(page,"Daftar perjalanan",null,null);page.addView(Ui.gap(this,12));
        }
        for(int i=0;i<plans.size();i++){final int index=i;TripPlanner.Plan p=plans.get(i);if(p==null)continue;FrameLayout card=imageCard(i%2==0?R.drawable.tugu_pahlawan:R.drawable.surabaya_kuliner,185);
            LinearLayout labels=Ui.column(this);labels.setGravity(Gravity.BOTTOM);labels.setPadding(Ui.dp(this,16),0,Ui.dp(this,16),Ui.dp(this,16));
            long timeVal=p.createdAt>0?p.createdAt:System.currentTimeMillis();
            labels.addView(Ui.text(this,"SAVED TRIP  ·  "+new SimpleDateFormat("dd MMM yyyy",new Locale("id","ID")).format(new Date(timeVal)),11,Ui.LIME,true));
            labels.addView(Ui.gap(this,4));
            String titleText=p.title!=null&&!p.title.isEmpty()?p.title:"Surabaya Trip";
            labels.addView(Ui.text(this,titleText,20,Ui.WHITE,true));
            int stopCount=p.stops!=null?p.stops.size():0;
            labels.addView(Ui.text(this,stopCount+" stops  ·  "+TripPlanner.money(p.total),12,Ui.WHITE,false));card.addView(labels,new FrameLayout.LayoutParams(-1,-1));
            page.addView(card);card.setOnClickListener(v->{currentPlan=p;alternatives.clear();show("Result");});card.setOnLongClickListener(v->{new AlertDialog.Builder(this).setMessage("Delete this trip?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{try{if(!store.delete(p))toast("Could not delete trip.");}catch(Exception error){toast("Could not delete trip.");}show("Trips");}).show();return true;});
            page.addView(Ui.gap(this,14));}setPage(page);}

    private boolean stepPermission(){return Build.VERSION.SDK_INT<29||checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)==PackageManager.PERMISSION_GRANTED;}
    private void showActivity(){LinearLayout page=Ui.page(this);page.addView(Ui.title(this,"Activity & Sensors"));page.addView(Ui.gap(this,6));page.addView(Ui.caption(this,"Track your trip telemetry and sensor data in real-time."));page.addView(Ui.gap(this,20));
        LinearLayout stats=Ui.card(this);stats.setBackground(Ui.shape(Ui.TEAL,24,this));stats.addView(Ui.text(this,"ACTIVE TRACKING",11,Ui.LIME,true));stats.addView(Ui.gap(this,8));
        activityReadout=Ui.text(this,"",20,Ui.WHITE,true);stats.addView(activityReadout);updateActivityReadout();page.addView(stats);page.addView(Ui.gap(this,14));
        Button toggle=Ui.button(this,tracking?"Selesaikan & Simpan":"Mulai Tracking",true);page.addView(toggle,Ui.lp(this,-1,50));
        toggle.setOnClickListener(v->{if(!tracking){tracking=true;trackStart=SystemClock.elapsedRealtime();trackStartedAt=System.currentTimeMillis();stepBase=-1;steps=0;totalDistance=0;track.clear();toast("Tracking dimulai. Biarkan aplikasi terbuka.");}
            else {lastTrackMinutes=(SystemClock.elapsedRealtime()-trackStart)/60000;tracking=false;TripStore.TrackingRecord record=new TripStore.TrackingRecord();record.startedAt=trackStartedAt;record.durationMinutes=lastTrackMinutes;record.steps=steps;record.distanceMeters=totalDistance;record.pointCount=track.size();record.acceleration=acceleration;record.rotation=rotation;record.heading=heading;StringBuilder route=new StringBuilder();int stride=Math.max(1,(track.size()+499)/500);for(int i=0;i<track.size();i+=stride){GeoPoint point=track.get(i);if(route.length()>0)route.append(';');route.append(String.format(Locale.US,"%.6f,%.6f",point.getLatitude(),point.getLongitude()));}record.route=route.toString();toast(store.saveTracking(record)?"Hasil tracking tersimpan di perangkat.":"Hasil tracking belum dapat disimpan.");}show("Activity");});
        page.addView(Ui.gap(this,12));page.addView(Ui.caption(this,"Ringkasan disimpan saat tracking diselesaikan. Data tetap di perangkat ini."));
        List<TripStore.TrackingRecord> history=store.trackingHistory(5);
        page.addView(Ui.gap(this,24));section(page,"Riwayat Tracking",null,null);page.addView(Ui.gap(this,10));
        if(history.isEmpty()){LinearLayout empty=Ui.card(this);empty.addView(Ui.caption(this,"Belum ada perjalanan yang selesai direkam."));page.addView(empty);}
        for(TripStore.TrackingRecord record:history){LinearLayout item=Ui.card(this);item.addView(Ui.text(this,new SimpleDateFormat("dd MMM yyyy · HH:mm",new Locale("id","ID")).format(new Date(record.startedAt)),14,Ui.INK,true));item.addView(Ui.gap(this,6));item.addView(Ui.caption(this,String.format(Locale.getDefault(),"%.0f langkah · %.2f km · %d menit · %d titik GPS",record.steps,record.distanceMeters/1000,record.durationMinutes,record.pointCount)));item.addView(Ui.gap(this,5));item.addView(Ui.caption(this,String.format(Locale.getDefault(),"Sensor terakhir: aksel %.2f m/s² · gyro %.2f rad/s · arah %.0f°",record.acceleration,record.rotation,record.heading)));page.addView(item);page.addView(Ui.gap(this,10));}
        page.addView(Ui.gap(this,24));section(page,"Device Sensors",null,null);page.addView(Ui.gap(this,12));
        LinearLayout sensors=Ui.card(this);gpsReadout=Ui.caption(this,gpsStatus());sensors.addView(Ui.text(this,"GPS Location",13,Ui.INK,true));sensors.addView(gpsReadout);Button refresh=Ui.button(this,"Refresh GPS",false);sensors.addView(refresh,Ui.lp(this,-1,44));refresh.setOnClickListener(v->useCurrentLocation());
        sensorLine(sensors,"Step Counter",sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)==null?"Not available":stepPermission()?"Available":"Permission required");
        sensorLine(sensors,"Step Detector",sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)==null?"Not available":stepPermission()?"Available":"Permission required");
        sensorLine(sensors,"Accelerometer",sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)==null?"Not available":String.format(Locale.US,"%.1f m/s²",acceleration));
        sensorLine(sensors,"Gyroscope",sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)==null?"Not available":String.format(Locale.US,"%.2f rad/s",rotation));
        sensorLine(sensors,"Magnetometer",sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)==null?"Not available":String.format(Locale.US,"%.0f° (indicative)",heading));page.addView(sensors);
        page.addView(Ui.gap(this,24));section(page,"Camera Capture",null,null);page.addView(Ui.gap(this,12));
        Button camera=Ui.button(this,"Photo Recognition",false);page.addView(camera,Ui.lp(this,-1,48));camera.setOnClickListener(v->show("Photo"));
        page.addView(Ui.gap(this,24));section(page,"AI Server Settings",null,null);page.addView(Ui.gap(this,12));
        LinearLayout config=Ui.card(this);config.addView(Ui.caption(this,"Backend URL. Android Studio Emulator: http://10.0.2.2:8787"));config.addView(Ui.gap(this,10));
        EditText url=Ui.input(this,"http://10.0.2.2:8787",getBackendUrl());url.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);config.addView(url,Ui.lp(this,-1,50));config.addView(Ui.gap(this,10));
        Button save=Ui.button(this,"Save Backend URL",false);config.addView(save,Ui.lp(this,-1,44));save.setOnClickListener(v->{String value=url.getText().toString().trim();try{
            URI parsed= URI.create(value);if(parsed.getHost()==null||!("http".equalsIgnoreCase(parsed.getScheme())||"https".equalsIgnoreCase(parsed.getScheme()))||parsed.getUserInfo()!=null||parsed.getQuery()!=null||parsed.getFragment()!=null)throw new IllegalArgumentException();getSharedPreferences("settings",MODE_PRIVATE).edit().putString("backend",value).apply();toast("Backend URL saved.");}catch(Exception e){toast("Enter a valid HTTP or HTTPS backend address.");}});Button advanced=Ui.button(this,"Advanced Settings",false);page.addView(advanced,Ui.lp(this,-1,48));config.setVisibility(View.GONE);page.addView(config);advanced.setOnClickListener(v->config.setVisibility(config.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));TextView health=Ui.caption(this,"Backend not checked");config.addView(health);Button check=Ui.button(this,"Check AI Backend",false);config.addView(check,Ui.lp(this,-1,44));check.setOnClickListener(v->{health.setText("Checking...");String base=getBackendUrl();io.execute(()->{String result;try{HttpURLConnection c=(HttpURLConnection)new URL(base.replaceAll("/+$","")+"/health").openConnection();c.setConnectTimeout(5000);c.setReadTimeout(5000);try{String raw;try(BufferedReader reader=new BufferedReader(new InputStreamReader(c.getInputStream()))){raw=reader.readLine();}JSONObject j=new JSONObject(raw);result=j.optBoolean("aiConfigured")?"Backend reachable; Gemini key configured (API not yet verified)":"Backend reachable; Gemini key missing";}finally{c.disconnect();}}catch(Exception e){result="Backend unavailable; local planner works offline";}String finalResult=result;runOnUiThread(()->{if(!isDestroyed())health.setText(finalResult);});});});
        setPage(page);
    }
    private void showPhoto(){
        LinearLayout page=Ui.page(this);
        page.addView(Ui.title(this,"Photo Recognition"));
        page.addView(Ui.gap(this,6));
        page.addView(Ui.caption(this,"Kenali destinasi dari foto yang kamu ambil atau pilih."));
        page.addView(Ui.gap(this,20));
        LinearLayout previewCard=Ui.card(this);
        previewCard.addView(Ui.text(this,"Pratinjau foto",16,Ui.INK,true));
        previewCard.addView(Ui.gap(this,5));
        previewCard.addView(Ui.caption(this,selectedPhoto==null?"Belum ada foto yang dipilih.":(photoBusy?"Sedang memindai foto dengan AI...":"Foto siap untuk diidentifikasi.")));
        previewCard.addView(Ui.gap(this,14));
        FrameLayout previewFrame=new FrameLayout(this);
        previewFrame.setBackground(Ui.shape(0xFFEAF3E5,18,this));
        previewFrame.setClipToOutline(true);
        photoPreview=new ImageView(this);
        photoPreview.setScaleType(selectedPhoto==null?ImageView.ScaleType.CENTER_INSIDE:ImageView.ScaleType.FIT_CENTER);
        if(selectedPhoto!=null)photoPreview.setImageBitmap(selectedPhoto);
        previewFrame.addView(photoPreview,new FrameLayout.LayoutParams(-1,-1));
        if(selectedPhoto==null){
            LinearLayout placeholder=Ui.column(this);
            placeholder.setGravity(Gravity.CENTER);
            placeholder.addView(new MlakuIcon(this,"camera",Ui.TEAL),Ui.lp(this,42,42));
            placeholder.addView(Ui.gap(this,10));
            TextView hint=Ui.text(this,"Foto destinasi akan tampil di sini",12,Ui.MUTED,false);
            hint.setGravity(Gravity.CENTER);
            placeholder.addView(hint);
            previewFrame.addView(placeholder,new FrameLayout.LayoutParams(-1,-1));
        }
        previewCard.addView(previewFrame,Ui.lp(this,-1,selectedPhoto==null?160:220));
        section(page,"Pilih sumber foto",null,null);
        page.addView(Ui.gap(this,10));
        page.addView(actionCard("camera","Ambil foto","Gunakan kamera perangkat",false,()->{
            if(photoBusy){toast("Tunggu proses pemindaian selesai.");return;}
            if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.CAMERA},11);
            else openCamera();
        }));
        page.addView(Ui.gap(this,10));
        page.addView(actionCard("image","Pilih dari galeri","Gunakan foto yang sudah tersimpan",false,()->{
            if(photoBusy){toast("Tunggu proses pemindaian selesai.");return;}
            openGallery();
        }));
        if(selectedPhoto!=null&&!photoBusy){
            TextView clear=Ui.text(this,"Hapus foto",13,Ui.MUTED,true);
            clear.setGravity(Gravity.CENTER);
            clear.setPadding(0,Ui.dp(this,14),0,Ui.dp(this,14));
            page.addView(clear);
            clear.setOnClickListener(v->{selectedPhoto=null;photoResult="";photoPlaceId="";photoVisionResult=null;show("Photo");});
        }
        page.addView(Ui.gap(this,18));
        page.addView(previewCard);
        page.addView(Ui.gap(this,18));
        LinearLayout identifyCard=Ui.card(this);
        identifyCard.setBackground(Ui.shape(0xFFE6F2E8,24,this));
        identifyCard.addView(Ui.text(this,"Identifikasi destinasi",16,Ui.INK,true));
        identifyCard.addView(Ui.gap(this,5));
        identifyCard.addView(Ui.caption(this,photoBusy?"AI sedang memindai dan menganalisis foto...":"AI akan mencari landmark atau tempat wisata dalam foto."));
        identifyCard.addView(Ui.gap(this,8));
        TextView aiStatus=Ui.caption(this,photoAiReady?"Server AI siap. Foto dapat diidentifikasi.":"Memeriksa koneksi server AI...");
        identifyCard.addView(aiStatus);
        if(photoBusy){
            identifyCard.addView(Ui.gap(this,12));
            LinearLayout loadingRow=Ui.row(this);
            ProgressBar spinner=new ProgressBar(this);
            spinner.setIndeterminate(true);
            loadingRow.addView(spinner,Ui.lp(this,24,24));
            loadingRow.addView(Ui.hgap(this,10));
            loadingRow.addView(Ui.text(this,"Memindai gambar dengan Gemini...",13,Ui.TEAL,true));
            identifyCard.addView(loadingRow);
        }
        identifyCard.addView(Ui.gap(this,14));
        Button identify=Ui.button(this,photoBusy?"Sedang memindai foto...":(photoAiReady?(selectedPhoto==null?"Pilih foto untuk identifikasi":"Identifikasi dengan AI"):"Memeriksa AI..."),true);
        identifyCard.addView(identify,Ui.lp(this,-1,50));
        boolean initialCanIdentify=photoAiReady&&selectedPhoto!=null&&!photoBusy;
        identify.setEnabled(initialCanIdentify);identify.setAlpha(initialCanIdentify?1f:.5f);
        checkPhotoAi(aiStatus,identify);
        identify.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Identifikasi foto").setMessage("Foto yang dipilih akan dikirim ke backend dan Gemini untuk mengenali landmark. Lanjutkan?").setNegativeButton("Batal",null).setPositiveButton("Kirim foto",(d,w)->{
            photoBusy=true;photoVisionResult=null;photoResult="";photoPlaceId="";
            Bitmap sent=selectedPhoto;show("Photo");
            VisionClient.identify(getBackendUrl(),sent,result->runOnUiThread(()->{
                if(isDestroyed())return;photoBusy=false;
                if(sent!=selectedPhoto){if(tab.equals("Photo"))show("Photo");return;}
                photoVisionResult=result;
                photoPlaceId=result.placeId;
                photoResult=result.message;
                if(tab.equals("Photo"))show("Photo");
            }));
        }).show());
        identifyCard.addView(Ui.gap(this,10));
        TextView aiSettings=Ui.text(this,"Pengaturan server AI  ›",12,Ui.TEAL,true);
        aiSettings.setGravity(Gravity.CENTER);
        identifyCard.addView(aiSettings);
        aiSettings.setOnClickListener(v->showPhotoAiSettings());
        page.addView(identifyCard);
        if(photoVisionResult!=null||!photoResult.isEmpty()){
            page.addView(Ui.gap(this,18));
            LinearLayout resultCard=Ui.card(this);
            resultCard.addView(Ui.text(this,"Hasil identifikasi",16,Ui.INK,true));
            resultCard.addView(Ui.gap(this,10));
            if(photoVisionResult!=null&&photoVisionResult.error!=null&&!photoVisionResult.error.isEmpty()){
                resultCard.addView(Ui.text(this,"Identifikasi belum berhasil",14,Ui.INK,true));
                resultCard.addView(Ui.gap(this,4));
                resultCard.addView(Ui.caption(this,photoVisionResult.error));
            } else if(photoVisionResult!=null&&photoVisionResult.recognized){
                TripPlanner.Place identified=TripPlanner.find(photoVisionResult.placeId);
                String destName=identified!=null?identified.name:photoVisionResult.name;
                String destDesc=!photoVisionResult.description.isEmpty()?photoVisionResult.description:photoVisionResult.message;
                String destCategory=identified!=null?identified.category:(photoVisionResult.category.isEmpty()?"—":photoVisionResult.category);
                String destLocation=identified!=null?(identified.area+", Surabaya"):(photoVisionResult.location.isEmpty()?"—":photoVisionResult.location);
                addPhotoField(resultCard,"Nama Destinasi",destName,true);
                addPhotoField(resultCard,"Deskripsi",destDesc,false);
                addPhotoField(resultCard,"Kategori",destCategory,false);
                addPhotoField(resultCard,"Lokasi",destLocation,false);
                if(identified!=null){
                    resultCard.addView(Ui.caption(this,"Estimasi tiket: "+TripPlanner.money(identified.estimatedPrice)+" per orang"));
                    resultCard.addView(Ui.gap(this,14));
                    Button viewMap=Ui.button(this,"Lihat di peta",false);
                    resultCard.addView(viewMap,Ui.lp(this,-1,46));
                    viewMap.setOnClickListener(v->{mapTarget=identified.id;show("Explore");});
                    resultCard.addView(Ui.gap(this,10));
                    Button add=Ui.button(this,"Tambah ke itinerary",true);
                    resultCard.addView(add,Ui.lp(this,-1,46));
                    add.setOnClickListener(v->addIdentifiedToItinerary(identified));
                } else {
                    resultCard.addView(Ui.gap(this,6));
                    resultCard.addView(Ui.caption(this,"Destinasi dikenali oleh AI, namun belum tersedia pada katalog itinerary Surabaya."));
                }
            } else {
                resultCard.addView(Ui.text(this,"Destinasi tidak dikenali",15,Ui.INK,true));
                resultCard.addView(Ui.gap(this,6));
                String reason=photoVisionResult!=null&&!photoVisionResult.description.isEmpty()?photoVisionResult.description:photoResult;
                if(reason.isEmpty())reason="Foto belum dapat dipastikan sebagai destinasi atau landmark tertentu.";
                resultCard.addView(Ui.caption(this,reason));
                resultCard.addView(Ui.gap(this,6));
                resultCard.addView(Ui.caption(this,"Coba gunakan foto landmark yang lebih jelas dan pencahayaan cukup."));
            }
            page.addView(resultCard);
        }
        setPage(page);
    }
    private void addPhotoField(LinearLayout card,String label,String value,boolean highlight){
        card.addView(Ui.text(this,label,11,Ui.MUTED,true));
        card.addView(Ui.gap(this,2));
        card.addView(Ui.text(this,value,highlight?17:13,highlight?Ui.TEAL:Ui.INK,highlight));
        card.addView(Ui.gap(this,10));
    }
    private void addIdentifiedToItinerary(TripPlanner.Place identified){
        if(currentPlan==null||currentPlan.stops.isEmpty()){
            toast("Buat itinerary terlebih dahulu.");
            show("Plan");
            return;
        }
        for(TripPlanner.Stop stop:currentPlan.stops){
            if(identified.id.equals(stop.placeId)){
                toast("Destinasi ini sudah ada di itinerary aktif.");
                return;
            }
        }
        if(!TripPlanner.additions(currentPlan).contains(identified)){
            toast("Lokasi tidak sesuai kategori, waktu, atau budget rencana aktif.");
            return;
        }
        TripPlanner.add(currentPlan,identified);
        rememberPlan(currentPlan);
        toast(identified.name+" ditambahkan ke itinerary.");
        show("Result");
    }
    private void checkPhotoAi(TextView status,Button identify){
        String base=getBackendUrl();
        io.execute(()->{String message;boolean ready=false;HttpURLConnection connection=null;try{
            connection=(HttpURLConnection)new URL(base.replaceAll("/+$","")+"/health").openConnection();connection.setConnectTimeout(4000);connection.setReadTimeout(4000);
            StringBuilder body=new StringBuilder();try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream()))){String line;while((line=reader.readLine())!=null)body.append(line);}
            JSONObject response=new JSONObject(body.toString());
            ready=response.optBoolean("ok")&&response.optBoolean("aiConfigured");
            message=ready?"Server AI siap. Foto dapat diidentifikasi.":"Server terhubung, tetapi GEMINI_API_KEY belum diatur.";
        }catch(Exception e){message="Server AI belum terhubung. Ketuk Pengaturan server AI di bawah.";}finally{if(connection!=null)connection.disconnect();}
            final boolean available=ready;final String result=message;runOnUiThread(()->{if(tab.equals("Photo")&&status.isAttachedToWindow()){photoAiReady=available;status.setText(result);boolean canIdentify=available&&selectedPhoto!=null&&!photoBusy;identify.setEnabled(canIdentify);identify.setAlpha(canIdentify?1f:.5f);if(!photoBusy)identify.setText(available?(selectedPhoto==null?"Pilih foto untuk identifikasi":"Identifikasi dengan AI"):"AI belum siap");}});
        });
    }
    private void showPhotoAiSettings(){
        LinearLayout content=Ui.column(this);content.setPadding(Ui.dp(this,20),Ui.dp(this,8),Ui.dp(this,20),0);
        content.addView(Ui.caption(this,"Alamat server di emulator: http://10.0.2.2:8787. Pada HP, gunakan alamat IP komputer di Wi-Fi yang sama."));
        content.addView(Ui.gap(this,12));
        EditText url=Ui.input(this,"http://10.0.2.2:8787",getBackendUrl());url.setSingleLine(true);content.addView(url,Ui.lp(this,-1,52));
        content.addView(Ui.gap(this,10));content.addView(Ui.caption(this,"Backend harus berjalan dengan GEMINI_API_KEY. Kunci API disimpan di server, bukan di aplikasi."));
        new AlertDialog.Builder(this).setTitle("Pengaturan server AI").setView(content).setNegativeButton("Batal",null).setPositiveButton("Simpan & cek",(dialog,which)->{
            String value=url.getText().toString().trim();try{URI parsed=URI.create(value);if(parsed.getHost()==null||!("http".equalsIgnoreCase(parsed.getScheme())||"https".equalsIgnoreCase(parsed.getScheme()))||parsed.getUserInfo()!=null||parsed.getQuery()!=null||parsed.getFragment()!=null)throw new IllegalArgumentException();getSharedPreferences("settings",MODE_PRIVATE).edit().putString("backend",value).apply();show("Photo");}catch(Exception e){toast("Masukkan alamat HTTP atau HTTPS yang valid.");}
        }).show();
    }
    private void sensorLine(LinearLayout box,String name,String value){LinearLayout row=Ui.row(this);row.addView(Ui.text(this,name,13,Ui.INK,true),new LinearLayout.LayoutParams(0,-2,1));TextView reading=Ui.text(this,value,12,Ui.MUTED,false);sensorValues.put(name,reading);row.addView(reading);box.addView(row);box.addView(Ui.gap(this,12));}
    private String getBackendUrl(){return getSharedPreferences("settings",MODE_PRIVATE).getString("backend","http://10.0.2.2:8787");}
    private void openGallery(){
        try{
            Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent,31);
        }catch(Exception e){
            try{
                Intent fallback=new Intent(Intent.ACTION_GET_CONTENT);
                fallback.setType("image/*");
                fallback.addCategory(Intent.CATEGORY_OPENABLE);
                fallback.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivityForResult(fallback,31);
            }catch(Exception ignored){toast("Pemilih gambar tidak tersedia.");}
        }
    }
    private void openCamera(){
        try{
            File folder=new File(getCacheDir(),"camera");
            if(!folder.exists()&&!folder.mkdirs())throw new java.io.IOException("Direktori kamera tidak tersedia.");
            File photo=File.createTempFile("mlaku_",".jpg",folder);
            cameraFile=photo;
            cameraUri=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",photo);
            Intent intent=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT,cameraUri);
            intent.setClipData(android.content.ClipData.newUri(getContentResolver(),"Mlaku photo",cameraUri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            startActivityForResult(intent,30);
        }catch(Exception e){cameraUri=null;if(cameraFile!=null)cameraFile.delete();cameraFile=null;toast("Kamera tidak tersedia. Pilih foto dari galeri.");}
    }
    private Bitmap loadPhoto(Uri uri) throws Exception {
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        try(InputStream in=getContentResolver().openInputStream(uri)){
            if(in==null)throw new java.io.IOException("Foto tidak dapat dibuka.");
            BitmapFactory.decodeStream(in,null,bounds);
        }
        if(bounds.outWidth<=0||bounds.outHeight<=0)throw new java.io.IOException("Foto tidak dapat dibaca.");
        BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=1;
        options.inPreferredConfig=Bitmap.Config.ARGB_8888;
        while(Math.max(bounds.outWidth,bounds.outHeight)/options.inSampleSize>1600)options.inSampleSize*=2;
        Bitmap image;
        try(InputStream in=getContentResolver().openInputStream(uri)){
            if(in==null)throw new java.io.IOException("Foto tidak dapat dibuka.");
            image=BitmapFactory.decodeStream(in,null,options);
        }
        if(image==null)throw new java.io.IOException("Foto tidak dapat dibaca.");
        int orientation=ExifInterface.ORIENTATION_NORMAL;
        try(InputStream exifIn=getContentResolver().openInputStream(uri)){
            if(exifIn!=null)orientation=new ExifInterface(exifIn).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL);
        }catch(Exception ignored){}
        Matrix matrix=new Matrix();
        switch(orientation){
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: matrix.postScale(-1,1); break;
            case ExifInterface.ORIENTATION_ROTATE_180: matrix.postRotate(180); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: matrix.postScale(1,-1); break;
            case ExifInterface.ORIENTATION_TRANSPOSE: matrix.postRotate(90); matrix.postScale(-1,1); break;
            case ExifInterface.ORIENTATION_ROTATE_90: matrix.postRotate(90); break;
            case ExifInterface.ORIENTATION_TRANSVERSE: matrix.postRotate(270); matrix.postScale(-1,1); break;
            case ExifInterface.ORIENTATION_ROTATE_270: matrix.postRotate(270); break;
            default: break;
        }
        int maxEdge=Math.max(image.getWidth(),image.getHeight());
        if(maxEdge>1280){
            float scale=1280f/maxEdge;
            matrix.postScale(scale,scale);
        }
        if(matrix.isIdentity())return image;
        Bitmap transformed=Bitmap.createBitmap(image,0,0,image.getWidth(),image.getHeight(),matrix,true);
        if(transformed!=image)image.recycle();
        return transformed;
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK){if(request==30){cameraUri=null;if(cameraFile!=null)cameraFile.delete();cameraFile=null;}return;}
        try{
            if(request==30){
                Bitmap captured=null;
                if(cameraUri!=null)try{captured=loadPhoto(cameraUri);}catch(Exception ignored){}
                if(captured==null&&data!=null&&data.getExtras()!=null){Object thumbnail=data.getExtras().get("data");if(thumbnail instanceof Bitmap)captured=(Bitmap)thumbnail;}
                if(captured==null){toast("Kamera tidak mengembalikan foto. Coba galeri.");return;}
                selectedPhoto=captured;
            }else if(request==31&&data!=null&&data.getData()!=null){selectedPhoto=loadPhoto(data.getData());}
            else return;
            photoResult="";photoPlaceId="";photoVisionResult=null;show("Photo");
        }catch(Exception e){toast("Gambar gagal dibuka. Coba foto lain.");}
        finally{if(request==30){cameraUri=null;if(cameraFile!=null)cameraFile.delete();cameraFile=null;}}
    }
    private String exploreGroup(TripPlanner.Place place){
        String category=place.category.toLowerCase(Locale.ROOT);
        if(category.contains("makan")||category.contains("kuliner"))return "Kuliner";
        if(category.contains("alam"))return "Alam";
        if(category.contains("sejarah")||category.contains("budaya")||category.contains("religi")||category.contains("edukasi"))return "Budaya";
        return "Lainnya";
    }
    private boolean featuredPlace(String id){
        return Arrays.asList("tugu","museum10","tunjungan","taman","mangrove","kenjeran","suroboyo","ampel","zoo","tp").contains(id);
    }
    private BitmapDrawable explorePin(TripPlanner.Place place,boolean selected){
        int size=Ui.dp(this,selected?48:38),height=Ui.dp(this,selected?56:46);
        Bitmap bitmap=Bitmap.createBitmap(size,height,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        String group=exploreGroup(place);
        int color=group.equals("Kuliner")?0xFFD88D43:group.equals("Alam")?0xFF559E7F:group.equals("Budaya")?Ui.TEAL:0xFF7186A4;
        float cx=size/2f,cy=size*.42f,r=size*.39f;
        Path tail=new Path();tail.moveTo(cx-r*.55f,cy+r*.55f);tail.lineTo(cx,height-Ui.dp(this,2));tail.lineTo(cx+r*.55f,cy+r*.55f);tail.close();
        paint.setColor(selected?Ui.LIME:color);canvas.drawPath(tail,paint);canvas.drawCircle(cx,cy,r,paint);
        paint.setColor(Ui.WHITE);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Ui.dp(this,selected?3:2));canvas.drawCircle(cx,cy,r-Ui.dp(this,2),paint);paint.setStyle(Paint.Style.FILL);
        if(selected){paint.setColor(color);canvas.drawCircle(cx,cy,r*.7f,paint);}
        String letter=group.equals("Kuliner")?"K":group.equals("Alam")?"A":group.equals("Budaya")?"B":"•";
        paint.setColor(Ui.WHITE);paint.setTypeface(Ui.getFont(this,true));paint.setTextSize(Ui.dp(this,selected?16:14));paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(letter,cx,cy-(paint.ascent()+paint.descent())/2,paint);
        return new BitmapDrawable(getResources(),bitmap);
    }
    private BitmapDrawable clusterPin(int count){
        int size=Ui.dp(this,46);Bitmap bitmap=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Ui.LIME);canvas.drawCircle(size/2f,size/2f,size*.48f,paint);paint.setColor(Ui.TEAL);canvas.drawCircle(size/2f,size/2f,size*.39f,paint);
        paint.setColor(Ui.WHITE);paint.setTypeface(Ui.getFont(this,true));paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(Ui.dp(this,16));String label=String.valueOf(count);canvas.drawText(label,size/2f,size/2f-(paint.ascent()+paint.descent())/2,paint);
        return new BitmapDrawable(getResources(),bitmap);
    }
    private double mapDistance(TripPlanner.Place a,TripPlanner.Place b){float[] result=new float[1];Location.distanceBetween(a.lat,a.lon,b.lat,b.lon,result);return result[0];}
    private void showExplore(){
        FrameLayout root=new FrameLayout(this);binding.content.addView(root);
        map=new MapView(this);final MapView exploreMap=map;
        exploreMap.setTileSource(new XYTileSource("OpenStreetMap",0,19,256,".png",new String[]{"https://tile.openstreetmap.org/"}));
        exploreMap.setMultiTouchControls(true);exploreMap.getController().setZoom(13.0);
        exploreMap.getController().setCenter(locationNearSurabaya()?new GeoPoint(currentLocation.getLatitude(),currentLocation.getLongitude()):new GeoPoint(-7.2575,112.7521));
        root.addView(exploreMap,new FrameLayout.LayoutParams(-1,-1));
        List<TripPlanner.Place> places=new ArrayList<>(TripPlanner.PLACES);places.add(TripPlanner.LUNCH);places.add(TripPlanner.DINNER);
        LinearLayout bottom=Ui.column(this);bottom.setPadding(Ui.dp(this,17),Ui.dp(this,15),Ui.dp(this,17),Ui.dp(this,17));bottom.setBackground(Ui.shape(Ui.WHITE,24,this));bottom.setElevation(Ui.dp(this,6));
        TextView selectedInfo=Ui.text(this,"Pilih pin untuk melihat tujuan",15,Ui.INK,true);bottom.addView(selectedInfo);
        bottom.addView(Ui.gap(this,4));
        TextView status=Ui.caption(this,"Peta menampilkan tempat unggulan. Gunakan filter untuk kategori lain.");bottom.addView(status);
        bottom.addView(Ui.gap(this,12));
        Button route=Ui.button(this,"Lihat rute ke tempat ini",true);bottom.addView(route,Ui.lp(this,-1,48));route.setVisibility(View.GONE);
        route.setOnClickListener(v->{TripPlanner.Place dest=TripPlanner.find(mapTarget);
            if(dest==null){toast("Pilih pin destinasi terlebih dahulu.");return;}
            if(!hasLocationPermission()||!gpsEnabled()||!locationNearSurabaya()){status.setText("Lokasi perangkat belum tersedia. Aktifkan GPS atau atur titik awal di Plan.");useCurrentLocation();return;}
            status.setText("Menghitung rute...");requestRoute(dest,status);
        });
        FrameLayout.LayoutParams bottomParams=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        bottomParams.setMargins(Ui.dp(this,16),0,Ui.dp(this,16),Ui.dp(this,16));root.addView(bottom,bottomParams);
        LinearLayout top=Ui.column(this);top.setPadding(Ui.dp(this,16),Ui.dp(this,14),Ui.dp(this,16),Ui.dp(this,14));top.setBackground(Ui.shape(Ui.WHITE,24,this));top.setElevation(Ui.dp(this,4));
        top.addView(Ui.text(this,"Jelajahi Surabaya",18,Ui.INK,true));
        top.addView(Ui.gap(this,3));top.addView(Ui.caption(this,"Pilih kategori, lalu ketuk pin untuk detail rute."));
        top.addView(Ui.gap(this,11));
        HorizontalScrollView filterScroll=new HorizontalScrollView(this);filterScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout filterRow=Ui.row(this);filterScroll.addView(filterRow);top.addView(filterScroll);
        top.addView(Ui.gap(this,7));top.addView(Ui.text(this,"B Budaya   ·   K Kuliner   ·   A Alam   ·   biru Lokasi saya",10,Ui.MUTED,false));
        FrameLayout.LayoutParams topParams=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);
        topParams.setMargins(Ui.dp(this,16),Ui.dp(this,16),Ui.dp(this,16),0);root.addView(top,topParams);
        List<Marker> visible=new ArrayList<>();final Marker[] active={null};final String[] filter={"Unggulan"};
        Runnable drawPins=()->{
            if(map!=exploreMap)return;
            exploreMap.getOverlays().removeAll(visible);visible.clear();active[0]=null;
            TripPlanner.Place selectedPlace=TripPlanner.find(mapTarget);
            double threshold=Math.min(2200,Math.max(180,156543.03*Math.cos(Math.toRadians(-7.2575))/Math.pow(2,exploreMap.getZoomLevelDouble())*Ui.dp(this,50)));
            List<List<TripPlanner.Place>> groups=new ArrayList<>();
            for(TripPlanner.Place place:places){
                if(!place.id.equals(mapTarget)&&!(filter[0].equals("Unggulan")?featuredPlace(place.id):exploreGroup(place).equals(filter[0])))continue;
                if(selectedPlace!=null&&!place.id.equals(selectedPlace.id)&&mapDistance(place,selectedPlace)<threshold)continue;
                boolean grouped=false;
                if(!place.id.equals(mapTarget))for(List<TripPlanner.Place> group:groups){if(!group.get(0).id.equals(mapTarget)&&mapDistance(group.get(0),place)<threshold){group.add(place);grouped=true;break;}}
                if(!grouped){List<TripPlanner.Place> group=new ArrayList<>();group.add(place);groups.add(group);}
            }
            for(List<TripPlanner.Place> group:groups){
                if(group.size()==1){
                    TripPlanner.Place place=group.get(0);
                    Marker marker=new Marker(exploreMap);marker.setPosition(new GeoPoint(place.lat,place.lon));
                    marker.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM);
                    boolean selected=place.id.equals(mapTarget);marker.setIcon(explorePin(place,selected));
                    marker.setTitle(place.name);marker.setSnippet(place.category+" · "+place.area);
                    if(selected){active[0]=marker;selectedInfo.setText(place.name);status.setText(place.category+" · "+place.area+" · estimasi "+TripPlanner.money(place.estimatedPrice));route.setVisibility(View.VISIBLE);}
                    marker.setOnMarkerClickListener((m,view)->{
                        if(active[0]!=null&&active[0]!=m){TripPlanner.Place previous=TripPlanner.find(mapTarget);if(previous!=null)active[0].setIcon(explorePin(previous,false));}
                        mapTarget=place.id;active[0]=m;m.setIcon(explorePin(place,true));selectedInfo.setText(place.name);route.setVisibility(View.VISIBLE);
                        status.setText(place.category+" · "+place.area+" · estimasi "+TripPlanner.money(place.estimatedPrice));
                        exploreMap.invalidate();return true;
                    });
                    exploreMap.getOverlays().add(marker);visible.add(marker);
                }else{
                    double latitude=0,longitude=0;for(TripPlanner.Place place:group){latitude+=place.lat;longitude+=place.lon;}
                    Marker cluster=new Marker(exploreMap);cluster.setPosition(new GeoPoint(latitude/group.size(),longitude/group.size()));
                    cluster.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_CENTER);cluster.setIcon(clusterPin(group.size()));
                    cluster.setTitle(group.size()+" tempat berdekatan");
                    cluster.setOnMarkerClickListener((m,view)->{
                        String[] names=new String[group.size()];for(int i=0;i<group.size();i++)names[i]=group.get(i).name;
                        new AlertDialog.Builder(this).setTitle(group.size()+" tempat di area ini").setItems(names,(dialog,index)->{
                            TripPlanner.Place chosen=group.get(index);mapTarget=chosen.id;
                            exploreMap.getOverlays().remove(cluster);visible.remove(cluster);
                            Marker selected=new Marker(exploreMap);selected.setPosition(new GeoPoint(chosen.lat,chosen.lon));
                            selected.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM);selected.setIcon(explorePin(chosen,true));
                            selected.setTitle(chosen.name);exploreMap.getOverlays().add(selected);visible.add(selected);active[0]=selected;
                            selectedInfo.setText(chosen.name);status.setText(chosen.category+" · "+chosen.area+" · estimasi "+TripPlanner.money(chosen.estimatedPrice));route.setVisibility(View.VISIBLE);
                            exploreMap.getController().animateTo(selected.getPosition());exploreMap.invalidate();
                        }).show();return true;
                    });
                    exploreMap.getOverlays().add(cluster);visible.add(cluster);
                }
            }
            exploreMap.invalidate();
        };
        for(String category:new String[]{"Unggulan","Budaya","Kuliner","Alam","Lainnya"}){
            TextView chip=Ui.chip(this,category,category.equals(filter[0]));
            LinearLayout.LayoutParams chipParams=Ui.lp(this,-2,38);chipParams.rightMargin=Ui.dp(this,8);filterRow.addView(chip,chipParams);
            chip.setOnClickListener(v->{filter[0]=category;for(int i=0;i<filterRow.getChildCount();i++){TextView item=(TextView)filterRow.getChildAt(i);boolean chosen=item.getText().toString().equals(category);item.setBackground(chosen?Ui.shape(Ui.TEAL,30,this):Ui.stroke(Ui.WHITE,0xFFD8E2DC,30,this));item.setTextColor(chosen?Ui.WHITE:Ui.MUTED);}
                mapTarget="";selectedInfo.setText("Pilih pin untuk melihat tujuan");status.setText("Menampilkan kategori "+category+".");route.setVisibility(View.GONE);drawPins.run();
            });
        }
        drawPins.run();
        if(!mapTarget.isEmpty()){TripPlanner.Place target=TripPlanner.find(mapTarget);if(target!=null){exploreMap.getController().setCenter(new GeoPoint(target.lat,target.lon));exploreMap.getController().setZoom(14.5);}}
        refreshGpsLabels();exploreMap.onResume();
    }
    private BitmapDrawable numberedPin(String label,boolean special){
        int width=Ui.dp(this,36),height=Ui.dp(this,45);
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        int color;
        if(label.equals("A"))color=Ui.TEAL;
        else if(label.equals("L")||label.equals("D"))color=0xFFD88D43;
        else {int number;try{number=Integer.parseInt(label);}catch(Exception ignored){number=1;}int[] colors={Ui.LIME,0xFF559E7F,0xFF7186A4};color=colors[(number-1)%colors.length];}
        float cx=width/2f,cy=width*.43f,r=width*.41f;
        Path tail=new Path();tail.moveTo(cx-r*.58f,cy+r*.55f);tail.lineTo(cx,height-Ui.dp(this,2));tail.lineTo(cx+r*.58f,cy+r*.55f);tail.close();
        paint.setColor(color);canvas.drawPath(tail,paint);canvas.drawCircle(cx,cy,r,paint);
        paint.setColor(Ui.WHITE);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Ui.dp(this,2));canvas.drawCircle(cx,cy,r-Ui.dp(this,2),paint);paint.setStyle(Paint.Style.FILL);
        paint.setColor(color==Ui.LIME?Ui.TEAL:Ui.WHITE);paint.setTypeface(Ui.getFont(this,true));paint.setTextSize(Ui.dp(this,16));paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(label,cx,cy-(paint.ascent()+paint.descent())/2,paint);
        return new BitmapDrawable(getResources(),bitmap);
    }
    private void showRouteScreen(){
        final TripPlanner.Plan plan=currentPlan;if(plan==null||plan.stops.isEmpty()){showExplore();return;}
        LinearLayout shell=Ui.column(this);
        shell.setBackgroundColor(Ui.BG);
        binding.content.addView(shell,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout header=Ui.row(this);
        header.setPadding(Ui.dp(this,18),Ui.dp(this,18),Ui.dp(this,18),Ui.dp(this,18));
        header.setBackground(Ui.shape(Ui.TEAL,26,this));
        LinearLayout.LayoutParams headerParams=Ui.lp(this,-1,-2);
        headerParams.setMargins(Ui.dp(this,12),Ui.dp(this,12),Ui.dp(this,12),0);
        shell.addView(header,headerParams);
        MlakuIcon backIcon=new MlakuIcon(this,"back",Ui.WHITE);
        header.addView(backIcon,Ui.lp(this,32,42));
        backIcon.setContentDescription("Kembali ke itinerary");
        backIcon.setOnClickListener(v->show("Result"));
        LinearLayout brand=Ui.column(this);
        brand.setPadding(Ui.dp(this,12),0,Ui.dp(this,16),0);
        brand.addView(Ui.text(this,"Mlaku",21,Ui.WHITE,true));
        header.addView(brand);
        View divider=new View(this);
        divider.setBackgroundColor(0x66FFFFFF);
        header.addView(divider,Ui.lp(this,1,36));
        LinearLayout heading=Ui.column(this);
        heading.setPadding(Ui.dp(this,14),0,0,0);
        heading.addView(Ui.text(this,"Route Perjalanan",18,Ui.WHITE,true));
        heading.addView(Ui.text(this,"Ringkasan itinerary aktif",11,0xFFE5F3EA,false));
        header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout body=Ui.column(this);
        body.setPadding(Ui.dp(this,16),Ui.dp(this,16),Ui.dp(this,16),Ui.dp(this,28));
        shell.addView(Ui.scroll(this,body),new LinearLayout.LayoutParams(-1,0,1));
        map=new MapView(this);
        map.setTileSource(new XYTileSource("OpenStreetMap",0,19,256,".png",new String[]{"https://tile.openstreetmap.org/"}));
        map.setMultiTouchControls(true);
        map.getController().setZoom(12.5);
        GeoPoint origin=new GeoPoint(plan.options.lat,plan.options.lon);
        map.getController().setCenter(origin);
        FrameLayout mapFrame=new FrameLayout(this);
        mapFrame.setBackground(Ui.shape(Ui.WHITE,24,this));
        mapFrame.setClipToOutline(true);
        mapFrame.setElevation(Ui.dp(this,2));
        mapFrame.addView(map,new FrameLayout.LayoutParams(-1,-1));
        body.addView(mapFrame,Ui.lp(this,-1,340));
        MlakuIcon locate=new MlakuIcon(this,"pin",Ui.TEAL);
        locate.setBackground(Ui.shape(Ui.WHITE,24,this));
        locate.setElevation(Ui.dp(this,4));
        FrameLayout.LayoutParams locateParams=new FrameLayout.LayoutParams(Ui.dp(this,46),Ui.dp(this,46),Gravity.BOTTOM|Gravity.RIGHT);
        locateParams.setMargins(0,0,Ui.dp(this,14),Ui.dp(this,14));
        mapFrame.addView(locate,locateParams);
        locate.setContentDescription("Fokus lokasi GPS");
        locate.setOnClickListener(v->{if(currentLocation!=null&&hasLocationPermission()&&gpsEnabled()&&SystemClock.elapsedRealtimeNanos()-currentLocation.getElapsedRealtimeNanos()<120000000000L){map.getController().animateTo(new GeoPoint(currentLocation.getLatitude(),currentLocation.getLongitude()));map.getController().setZoom(15.0);}else{useCurrentLocation();toast("Mencari lokasi; tekan kembali setelah GPS terdeteksi.");}});
        // Keep the map pinchable inside the itinerary scroll view.
        map.setOnTouchListener((v,event)->{v.getParent().requestDisallowInterceptTouchEvent(event.getActionMasked()!= MotionEvent.ACTION_UP&&event.getActionMasked()!= MotionEvent.ACTION_CANCEL);return false;});
        final List<GeoPoint> points=new ArrayList<>();final List<Marker> markers=new ArrayList<>();final List<String> names=new ArrayList<>(),times=new ArrayList<>(),labels=new ArrayList<>();points.add(origin);names.add(plan.options.origin);times.add(TripSchedule.clock(plan.options.start));labels.add("A");int number=0;
        for(TripPlanner.Stop st:plan.stops){TripPlanner.Place place=TripPlanner.find(st.placeId);if(place==null)continue;points.add(new GeoPoint(place.lat,place.lon));names.add(st.title);times.add(st.time+(st.endTime.isEmpty()?"":" – "+st.endTime));labels.add(st.detail.startsWith("Makan siang")?"L":st.detail.startsWith("Makan malam")?"D":String.valueOf(++number));}
        routeFocus=points.size()>1?1:0;routeNext=routeFocus;
        for(int i=0;i<points.size();i++){final int index=i;Marker m=new Marker(map);m.setPosition(points.get(i));m.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM);String label=labels.get(i);m.setIcon(numberedPin(label,!Character.isDigit(label.charAt(0))));m.setTitle(label+" · "+names.get(i));m.setSnippet(times.get(i));m.setOnMarkerClickListener((marker,view)->{routeFocus=index;marker.showInfoWindow();return true;});map.getOverlays().add(m);markers.add(m);}
        body.addView(Ui.gap(this,16));
        LinearLayout summary=Ui.card(this);
        LinearLayout metrics=Ui.row(this);
        routeKm=routeMetric(metrics,"pin","Total Jarak","—");
        routeEta=routeMetric(metrics,"clock","Perkiraan Waktu","—");
        routeMetric(metrics,"trips","Jumlah Titik",String.valueOf(points.size()));
        summary.addView(metrics);
        summary.addView(Ui.gap(this,12));
        TextView status=Ui.text(this,"Mengambil rute...",12,Ui.MUTED,false);
        status.setGravity(Gravity.CENTER);
        summary.addView(status);
        body.addView(summary);
        body.addView(Ui.gap(this,16));
        Button all=Ui.button(this,"➤   Tampilkan rute & jarak   ›",true);
        body.addView(all,Ui.lp(this,-1,54));
        body.addView(Ui.gap(this,10));
        Button detail=Ui.button(this,"▱   Rute ke titik terpilih   ›",false);
        body.addView(detail,Ui.lp(this,-1,54));
        body.addView(Ui.gap(this,10));
        Button focus=Ui.button(this,"Titik berikutnya",false);
        body.addView(focus,Ui.lp(this,-1,48));
        body.addView(Ui.gap(this,20));
        TextView selected=Ui.caption(this,"Tujuan dipilih: "+names.get(routeFocus));
        Runnable full=()->{if(points.size()<2){status.setText("Belum ada tujuan.");return;}if(!plan.options.transport.equals("Motor pribadi")&&!plan.options.transport.equals("Mobil pribadi")&&!plan.options.transport.equals("Transportasi online")){status.setText("Rute jalan/angkutan belum tersedia; jadwal tetap estimasi.");map.zoomToBoundingBox(BoundingBox.fromGeoPoints(points),true,Ui.dp(this,45));return;}requestRouteCoordinates(routeCoords(points),"Total rute",status);};
        all.setOnClickListener(v->full.run());detail.setOnClickListener(v->{if(points.size()<2)return;int i=Math.max(1,routeFocus);if(plan.options.transport.equals("Jalan kaki")||plan.options.transport.equals("Transportasi umum")){status.setText("Rute moda ini belum tersedia.");return;}requestRouteCoordinates(routeCoords(points.subList(i-1,i+1)),"Segmen "+labels.get(i-1)+" → "+labels.get(i),status);});
        focus.setOnClickListener(v->{if(points.size()<2)return;int i=Math.max(1,routeNext);routeFocus=i;map.getController().animateTo(points.get(i));map.getController().setZoom(16.0);markers.get(i).showInfoWindow();selected.setText("Tujuan: "+names.get(i));routeNext=i+1<points.size()?i+1:1;});
        section(body,"Urutan Rute",null,null);
        body.addView(Ui.gap(this,10));
        LinearLayout timeline=Ui.card(this);
        timeline.setPadding(Ui.dp(this,16),Ui.dp(this,6),Ui.dp(this,16),Ui.dp(this,6));
        for(int i=0;i<points.size();i++){
            final int index=i;
            LinearLayout row=Ui.row(this);
            row.setPadding(Ui.dp(this,4),Ui.dp(this,14),Ui.dp(this,4),Ui.dp(this,14));
            TextView marker=Ui.text(this,labels.get(i),16,Character.isDigit(labels.get(i).charAt(0))?Ui.TEAL:Ui.WHITE,true);
            marker.setGravity(Gravity.CENTER);
            marker.setBackground(Ui.shape(Character.isDigit(labels.get(i).charAt(0))?Ui.LIME:Ui.TEAL,22,this));
            row.addView(marker,Ui.lp(this,42,42));
            LinearLayout info=Ui.column(this);
            info.setPadding(Ui.dp(this,14),0,Ui.dp(this,8),0);
            info.addView(Ui.text(this,names.get(i),14,Ui.INK,true));
            info.addView(Ui.caption(this,times.get(i)));
            row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            row.addView(Ui.text(this,"›",26,Ui.TEAL,false));
            timeline.addView(row);
            row.setOnClickListener(v->{routeFocus=index;selected.setText("Tujuan dipilih: "+names.get(index));map.getController().animateTo(points.get(index));map.getController().setZoom(16.0);markers.get(index).showInfoWindow();});
            if(i<points.size()-1){View line=new View(this);line.setBackgroundColor(0xFFE8EEE8);LinearLayout.LayoutParams lineParams=Ui.lp(this,-1,1);lineParams.leftMargin=Ui.dp(this,56);timeline.addView(line,lineParams);}
        }
        body.addView(timeline);
        body.addView(Ui.gap(this,12));
        body.addView(selected);
        body.addView(Ui.gap(this,8));
        body.addView(Ui.caption(this,"© OpenStreetMap contributors · titik katalog estimasi"));
        map.onResume();final MapView activeMap=map;map.post(()->{if(map==activeMap&&tab.equals("Route")){if(points.size()>1)map.zoomToBoundingBox(BoundingBox.fromGeoPoints(points),true,Ui.dp(this,45));full.run();}});
    }
    private TextView routeMetric(LinearLayout row,String icon,String label,String value){LinearLayout col=Ui.column(this);col.setGravity(Gravity.CENTER);col.addView(new MlakuIcon(this,icon,Ui.TEAL),Ui.lp(this,24,24));TextView v=Ui.text(this,value,16,Ui.INK,true);v.setGravity(Gravity.CENTER);col.addView(v);TextView caption=Ui.text(this,label,10,Ui.MUTED,false);caption.setGravity(Gravity.CENTER);col.addView(caption);row.addView(col,new LinearLayout.LayoutParams(0,-2,1));return v;}
    private String routeCoords(List<GeoPoint> points){StringBuilder out=new StringBuilder();for(GeoPoint p:points){if(out.length()>0)out.append(';');out.append(String.format(Locale.US,"%.6f,%.6f",p.getLongitude(),p.getLatitude()));}return out.toString();}
    private boolean locationNearSurabaya(){if(currentLocation==null||SystemClock.elapsedRealtimeNanos()-currentLocation.getElapsedRealtimeNanos()>120000000000L)return false;float[] distance=new float[1];Location.distanceBetween(currentLocation.getLatitude(),currentLocation.getLongitude(),-7.2575,112.7521,distance);return distance[0]<25000;}
    private BitmapDrawable pin(int color){int w=Ui.dp(this,32),h=Ui.dp(this,44);Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setColor(color);Path path=new Path();path.moveTo(w/2f,h-2);path.cubicTo(w*.31f,h*.68f,w*.08f,h*.46f,w*.08f,h*.30f);
        path.cubicTo(w*.08f,h*.03f,w*.92f,h*.03f,w*.92f,h*.30f);path.cubicTo(w*.92f,h*.46f,w*.69f,h*.68f,w/2f,h-2);path.close();canvas.drawPath(path,paint);
        paint.setColor(color==Ui.TEAL?Ui.LIME:Ui.TEAL);canvas.drawCircle(w/2f,h*.32f,w*.13f,paint);return new BitmapDrawable(getResources(),bitmap);}
    private void requestRoute(TripPlanner.Place target,TextView status){Location origin=currentLocation;if(origin==null)return;requestRouteCoordinates(String.format(Locale.US,"%.6f,%.6f;%.6f,%.6f",origin.getLongitude(),origin.getLatitude(),target.lon,target.lat),"Ke "+target.name,status);}
    private void requestRouteCoordinates(String coords,String label,TextView status){final int request=++routeRequest;final MapView requestedMap=map;if(routeLine!=null&&map!=null){map.getOverlays().remove(routeLine);routeLine=null;map.invalidate();}status.setText("Loading driving route...");if(routeKm!=null){routeKm.setText("—");routeEta.setText("—");}
        io.execute(()->{try{String url="https://router.project-osrm.org/route/v1/driving/"+coords+"?overview=full&geometries=geojson";
            HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(12000);c.setRequestProperty("User-Agent","Mlaku-StudentProject/1.0");
            if(c.getResponseCode()!=200)throw new Exception("routing HTTP "+c.getResponseCode());StringBuilder raw=new StringBuilder();try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()))){String line;while((line=r.readLine())!=null)raw.append(line);}c.disconnect();
            JSONObject route=new JSONObject(raw.toString()).getJSONArray("routes").getJSONObject(0);double km=route.getDouble("distance")/1000, minutes=route.getDouble("duration")/60;
            JSONArray coordinates=route.getJSONObject("geometry").getJSONArray("coordinates");ArrayList<GeoPoint> points=new ArrayList<>();for(int i=0;i<coordinates.length();i++){JSONArray pair=coordinates.getJSONArray(i);points.add(new GeoPoint(pair.getDouble(1),pair.getDouble(0)));}
            runOnUiThread(()->{if(map==null||map!=requestedMap||request!=routeRequest||!(tab.equals("Explore")||tab.equals("Route")))return;if(routeLine!=null)map.getOverlays().remove(routeLine);Polyline line=new Polyline();routeLine=line;line.setPoints(points);line.getOutlinePaint().setColor(Ui.TEAL);line.getOutlinePaint().setStrokeWidth(Ui.dp(this,5));line.getOutlinePaint().setShadowLayer(Ui.dp(this,2),0,0,Ui.LIME);line.getOutlinePaint().setStrokeCap(Paint.Cap.ROUND);line.getOutlinePaint().setStrokeJoin(Paint.Join.ROUND);map.getOverlays().add(0,line);
                map.zoomToBoundingBox(BoundingBox.fromGeoPoints(points),true,Ui.dp(this,70));map.invalidate();if(routeKm!=null){routeKm.setText(String.format(Locale.getDefault(),"%.1f km",km));routeEta.setText(String.format(Locale.getDefault(),"%.0f mnt",minutes));}status.setText(String.format(Locale.getDefault(),"%s · %.1f km · %.0f menit (OSRM, kendaraan)",label,km,minutes));});
        }catch(Exception e){Log.w("MlakuRoute","OSRM route failed",e);runOnUiThread(()->{if(request==routeRequest&&map==requestedMap)showRouteFallback(coords,status,e);});}});}
    private void showRouteFallback(String coords,TextView status,Exception error){
        if(map==null)return;
        if(routeLine!=null){map.getOverlays().remove(routeLine);routeLine=null;}
        ArrayList<GeoPoint> points=new ArrayList<>();
        try{for(String pair:coords.split(";")){String[] values=pair.split(",");points.add(new GeoPoint(Double.parseDouble(values[1]),Double.parseDouble(values[0])));}}catch(Exception invalid){status.setText("Titik rute tidak valid. Pilih lokasi lain.");return;}
        if(points.size()<2){status.setText("Minimal dua titik diperlukan untuk rute.");return;}
        double meters=0;
        for(int i=1;i<points.size();i++){float[] distance=new float[1];Location.distanceBetween(points.get(i-1).getLatitude(),points.get(i-1).getLongitude(),points.get(i).getLatitude(),points.get(i).getLongitude(),distance);meters+=distance[0];}
        Polyline line=new Polyline();routeLine=line;line.setPoints(points);line.getOutlinePaint().setColor(Ui.TEAL);line.getOutlinePaint().setStrokeWidth(Ui.dp(this,4));line.getOutlinePaint().setPathEffect(new DashPathEffect(new float[]{Ui.dp(this,8),Ui.dp(this,6)},0));map.getOverlays().add(0,line);
        map.zoomToBoundingBox(BoundingBox.fromGeoPoints(points),true,Ui.dp(this,70));map.invalidate();
        if(routeKm!=null){routeKm.setText(String.format(Locale.getDefault(),"≈ %.1f km",meters/1000));routeEta.setText("—");}
        boolean connection=error instanceof java.net.UnknownHostException||error instanceof java.net.SocketTimeoutException||error instanceof java.net.ConnectException;
        status.setText((connection?"Koneksi rute tidak tersedia. ":"Rute jalan belum tersedia. ")+"Garis putus-putus dan jarak hanya perkiraan garis lurus. Ketuk tombol rute untuk mencoba lagi.");
    }
    @Override public void onBackPressed(){if(tab.equals("Photo")){show("Activity");}else if(tab.equals("Route")){show("Result");}else if(tab.equals("Result")){show("Plan");}else if(!tab.equals("Home")){show("Home");}else super.onBackPressed();}
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
}
