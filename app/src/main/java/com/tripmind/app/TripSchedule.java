package com.tripmind.app;

import java.util.*;
import org.json.*;

/** Local, explicitly estimated visit and transfer scheduling; not live opening hours. */
public final class TripSchedule {
    public static final String[] CATEGORIES={"Sejarah","Pantai","Alam","Mall & Shopping","Kuliner","Cafe & Healing","Hiburan","Edukasi","Budaya","Religi","Fotografi","City walk"};
    public static final String[] TRANSPORT={"Motor pribadi","Mobil pribadi","Transportasi online","Transportasi umum","Jalan kaki"};
    public static final class Options {
        public List<String> categories=new ArrayList<>();
        public int inputBudget=0;public boolean perPerson=false,lunch=true,dinner=true;public int start=540,end=1260;public String date="";
        public String origin="Pusat Surabaya (asumsi)",transport=TRANSPORT[0];
        public double lat=-7.2575,lon=112.7521;
        JSONObject toJson() throws JSONException {JSONObject j=new JSONObject();JSONArray a=new JSONArray();for(String c:categories)a.put(c);j.put("inputBudget",inputBudget);j.put("perPerson",perPerson);j.put("lunch",lunch);j.put("dinner",dinner);j.put("categories",a);j.put("date",date);j.put("start",start);j.put("end",end);j.put("origin",origin);j.put("transport",transport);j.put("lat",lat);j.put("lon",lon);return j;}
        static Options fromJson(JSONObject j){Options o=new Options();if(j==null)return o;JSONArray a=j.optJSONArray("categories");if(a!=null)for(int i=0;i<a.length();i++)o.categories.add(a.optString(i));o.inputBudget=j.optInt("inputBudget",0);o.perPerson=j.optBoolean("perPerson",false);o.lunch=j.optBoolean("lunch",true);o.dinner=j.optBoolean("dinner",true);o.date=j.optString("date","");o.start=j.optInt("start",540);o.end=j.optInt("end",1260);o.origin=j.optString("origin",o.origin);o.transport=j.optString("transport",o.transport);o.lat=j.optDouble("lat",o.lat);o.lon=j.optDouble("lon",o.lon);return o;}
        public static Options infer(String prompt){Options o=new Options();String q=prompt.toLowerCase(Locale.ROOT);if(q.contains("pantai"))o.categories.add("Pantai");if(q.contains("mall")||q.contains("belanja"))o.categories.add("Mall & Shopping");if(q.contains("healing")||q.contains("cafe")||q.contains("kafe"))o.categories.add("Cafe & Healing");if(q.contains("alam")&&!q.contains("tidak mau alam"))o.categories.add("Alam");if((q.contains("sejarah")||q.contains("museum"))&&!q.contains("tidak mau")&&!q.contains("jangan")&&!q.contains("hindari"))o.categories.add("Sejarah");if(q.contains("kuliner")&&!q.contains("tidak mau kuliner"))o.categories.add("Kuliner");return o;}
    }
    public static Options infer(String prompt){return Options.infer(prompt);}
    public static int parse(String t){String[] a=t.trim().replace('.',':').split(":",-1);if(a.length!=2)throw new IllegalArgumentException();int h=Integer.parseInt(a[0]),m=Integer.parseInt(a[1]);if(h<0||h>23||m<0||m>59)throw new IllegalArgumentException();return h*60+m;}
    public static String clock(int n){return String.format(Locale.ROOT,"%02d:%02d",n/60,n%60);}
    public static boolean category(TripPlanner.Place p,String c){switch(c){case "Pantai":return p.id.equals("kenjeran");case "Mall & Shopping":return Arrays.asList("tp","sutos","pakuwon","galaxy","atom").contains(p.id);case "Cafe & Healing":return p.category.equals("Alam")||p.category.equals("Lifestyle")||p.id.equals("zangrandi");case "Fotografi":return Arrays.asList("Alam","Budaya","Ikon kota","City walk","Sejarah").contains(p.category);default:return c.equalsIgnoreCase(p.category);}}
    public static boolean matches(TripPlanner.Place p,List<String> cats){return cats.isEmpty()||cats.stream().anyMatch(c->category(p,c));}
    public static boolean covers(List<TripPlanner.Place> places,List<String> cats){for(String c:cats)if(places.stream().noneMatch(p->category(p,c)))return false;return true;}
    public static void adjustShopping(TripPlanner.Plan p){
        p.total-=p.shoppingAllowance;p.shoppingAllowance=0;
        // Optional spending envelope, not a ticket price or compulsory purchase.
        if(p.mode.equals("Maksimalkan Budget")&&p.options.categories.contains("Mall & Shopping")&&p.stops.stream().anyMatch(st->{TripPlanner.Place place=TripPlanner.find(st.placeId);return place!=null&&category(place,"Mall & Shopping");})){
            int gap=(int)(p.budget*.96)-p.total;p.shoppingAllowance=Math.max(0,Math.min(gap,200000*p.people));p.total+=p.shoppingAllowance;
        }
    }
    public static int transport(Options o,int n){switch(o.transport){case "Jalan kaki":return 0;case "Transportasi umum":return 15000*n;case "Transportasi online":return 60000*((n+3)/4);case "Mobil pribadi":return 50000*((n+3)/4);default:return 25000*((n+1)/2);}}
    static double km(double lat,double lon,TripPlanner.Place p){return Math.hypot((lat-p.lat)*111,(lon-p.lon)*110);}
    static int transfer(double lat,double lon,TripPlanner.Place p,Options o){double speed=o.transport.equals("Jalan kaki")?4:o.transport.equals("Transportasi umum")?16:23;return (int)Math.ceil(km(lat,lon,p)*1.4/speed*60)+5;}
    static int duration(TripPlanner.Stop s,TripPlanner.Place p){if(TripPlanner.meal(s))return 60;if(p.category.equals("Lifestyle")||p.category.equals("Belanja")||p.id.equals("zoo"))return 90;if(p.category.equals("Alam")||p.category.equals("Sejarah")||p.category.equals("Edukasi"))return 60;return 45;}
    public static String activity(TripPlanner.Stop s){if(TripPlanner.meal(s))return s.detail.startsWith("Makan siang")?"Makan siang dan istirahat":"Makan malam dan istirahat";TripPlanner.Place p=TripPlanner.find(s.placeId);if(p==null)return "Kunjungan";switch(p.category){case "Sejarah":return "Jelajahi sejarah dan landmark";case "Alam":return "Nikmati alam, berjalan santai dan berfoto";case "Belanja":case "Lifestyle":return "Window shopping atau belanja sesuai alokasi";case "Kuliner":return "Cicipi kuliner atau dessert";case "Edukasi":return "Eksplorasi pameran dan belajar";case "Religi":return "Kunjungan religi dengan menghormati aturan lokasi";default:return "Eksplorasi kawasan dan berfoto";}}
    public static boolean arrange(TripPlanner.Plan p){Options o=p.options;if(p.stops.isEmpty())return false;if(o.start>=o.end)return false;
        List<TripPlanner.Stop> visits=new ArrayList<>();TripPlanner.Stop lunch=null,dinner=null;for(TripPlanner.Stop s:p.stops){if(s.detail.startsWith("Makan siang"))lunch=s;else if(s.detail.startsWith("Makan malam"))dinner=s;else visits.add(s);if(TripPlanner.find(s.placeId)==null)return false;}
        List<TripPlanner.Place> pp=new ArrayList<>();for(TripPlanner.Stop s:visits)pp.add(TripPlanner.find(s.placeId));if(!covers(pp,o.categories)||pp.stream().filter(x->category(x,"Mall & Shopping")).count()>2)return false;
        // Nearest-neighbor order with meal insertion explored at every possible position.
        List<TripPlanner.Stop> ordered=new ArrayList<>();double lat=o.lat,lon=o.lon;while(!visits.isEmpty()){final double a=lat,b=lon;visits.sort(Comparator.comparingDouble(s->km(a,b,TripPlanner.find(s.placeId))));TripPlanner.Stop s=visits.remove(0);ordered.add(s);TripPlanner.Place place=TripPlanner.find(s.placeId);lat=place.lat;lon=place.lon;}
        List<TripPlanner.Stop> best=null;int bestEnd=Integer.MAX_VALUE;
        for(int i=0;i<=(lunch==null?0:ordered.size());i++){List<TripPlanner.Stop> list=new ArrayList<>(ordered);if(lunch!=null)list.add(i,lunch);for(int k=(lunch==null?0:i+1);k<=(dinner==null?(lunch==null?0:i+1):list.size());k++){List<TripPlanner.Stop> seq=new ArrayList<>(list);if(dinner!=null)seq.add(k,dinner);int end=simulate(seq,o,false);if(end>=0&&end<bestEnd){bestEnd=end;best=seq;}}}
        if(best==null)return false;simulate(best,o,true);p.stops.clear();p.stops.addAll(best);return true;
    }
    static int simulate(List<TripPlanner.Stop> seq,Options o,boolean write){int time=o.start;double lat=o.lat,lon=o.lon;for(TripPlanner.Stop s:seq){TripPlanner.Place p=TripPlanner.find(s.placeId);int travel=transfer(lat,lon,p,o);int arrive=time+travel;int dur=duration(s,p);if(s.detail.startsWith("Makan siang")){arrive=Math.max(arrive,11*60+30);if(arrive>14*60)return -1;}else if(s.detail.startsWith("Makan malam")){arrive=Math.max(arrive,17*60+30);if(arrive>20*60)return -1;}if(arrive+dur>o.end)return -1;if(write){s.time=clock(arrive);s.endTime=clock(arrive+dur);s.travelMinutes=travel;s.durationMinutes=dur;}time=arrive+dur;lat=p.lat;lon=p.lon;}return time;}
    public static boolean canRemove(TripPlanner.Plan p,TripPlanner.Stop old){TripPlanner.Plan copy=new TripPlanner.Plan();copy.options=p.options;for(TripPlanner.Stop s:p.stops)if(s!=old)copy.stops.add(new TripPlanner.Stop(s.time,s.title,s.detail,s.placeId,s.cost));return arrange(copy);}
    public static boolean canEdit(TripPlanner.Plan p,TripPlanner.Stop old,TripPlanner.Place place){TripPlanner.Plan copy=new TripPlanner.Plan();copy.options=p.options;for(TripPlanner.Stop s:p.stops){if(s==old)copy.stops.add(new TripPlanner.Stop("",place.name,s.detail,place.id,0));else copy.stops.add(new TripPlanner.Stop(s.time,s.title,s.detail,s.placeId,s.cost));}if(old==null)copy.stops.add(new TripPlanner.Stop("",place.name,place.category,place.id,0));return arrange(copy);}
}
