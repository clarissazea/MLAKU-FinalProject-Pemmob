package com.tripmind.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class TripPlanner {
    public static final class Place {
        public final String id, name, category, area;
        public final double lat, lon;
        public final int estimatedPrice;
        public Place(String id, String name, String category, String area, double lat, double lon, int estimatedPrice) {
            this.id=id; this.name=name; this.category=category; this.area=area;
            this.lat=lat; this.lon=lon; this.estimatedPrice=estimatedPrice;
        }
    }
    // Sebagian harga adalah simulasi; tarif Museum Sepuluh Nopember mengikuti sumber resmi yang dicatat di README.
    public static final List<Place> PLACES = Collections.unmodifiableList(Arrays.asList(
        new Place("tugu", "Tugu Pahlawan", "Sejarah", "Krembangan", -7.2456, 112.7378, 0),
        new Place("museum10", "Museum Sepuluh Nopember", "Sejarah", "Krembangan", -7.2452, 112.7384, 8000),
        new Place("monkasel", "Monumen Kapal Selam", "Sejarah", "Genteng", -7.2656, 112.7502, 20000),
        new Place("balai", "Balai Pemuda", "Budaya", "Genteng", -7.2649, 112.7442, 0),
        new Place("taman", "Taman Bungkul", "Alam", "Wonokromo", -7.2914, 112.7392, 0),
        new Place("suroboyo", "Patung Suro dan Boyo", "Ikon kota", "Wonokromo", -7.2966, 112.7483, 0),
        new Place("zoo", "Kebun Binatang Surabaya", "Alam", "Wonokromo", -7.2957, 112.7368, 25000),
        new Place("ampel", "Kawasan Wisata Ampel", "Budaya", "Semampir", -7.2314, 112.7420, 0),
        new Place("kotalama", "Kawasan Kota Lama", "Sejarah", "Krembangan", -7.2365,112.7358,0),
        new Place("tunjungan", "Jalan Tunjungan", "City walk", "Genteng", -7.2595,112.7407,0),
        new Place("mangrove", "Ekowisata Mangrove Wonorejo", "Alam", "Rungkut", -7.3106,112.8215,30000),
        new Place("kenjeran", "Pantai Kenjeran", "Alam", "Bulak", -7.2385,112.7955,15000),
        new Place("sanggar", "Sanggar Agung", "Budaya", "Bulak", -7.2470,112.7990,15000),
        new Place("suroboyobridge", "Jembatan Suroboyo", "City walk", "Bulak", -7.2310,112.7890,0),
        new Place("museumkota", "Museum Surabaya - Siola", "Sejarah", "Genteng", -7.2569,112.7377,0),
        new Place("pendidikan", "Museum Pendidikan", "Edukasi", "Genteng", -7.2562,112.7413,5000),
        new Place("museumolahraga", "Museum Olahraga Surabaya", "Edukasi", "Tambaksari", -7.2537,112.7588,5000),
        new Place("hutan", "Hutan Kota Pakal", "Alam", "Pakal", -7.2400,112.6100,0),
        new Place("flora", "Taman Flora", "Alam", "Gubeng", -7.2903,112.7568,0),
        new Place("harmoni", "Taman Harmoni", "Alam", "Sukolilo", -7.2965,112.8007,0),
        new Place("prestasi", "Taman Prestasi", "Alam", "Genteng", -7.2630,112.7460,0),
        new Place("pelangi", "Taman Pelangi", "Alam", "Gayungan", -7.3292,112.7300,0),
        new Place("bambu", "Hutan Bambu Keputih", "Alam", "Sukolilo", -7.2960,112.7990,0),
        new Place("sunan", "Makam Sunan Ampel", "Religi", "Semampir", -7.2308,112.7420,0),
        new Place("masjid", "Masjid Nasional Al Akbar", "Religi", "Jambangan", -7.3360,112.7153,0),
        new Place("chengho", "Masjid Cheng Hoo", "Religi", "Genteng", -7.2503,112.7462,0),
        new Place("atom", "Pasar Atom", "Belanja", "Pabean Cantian", -7.2414,112.7415,0),
        new Place("kyakya", "Kawasan Kembang Jepun", "Kuliner", "Pabean Cantian", -7.2380,112.7430,15000),
        new Place("tp", "Tunjungan Plaza", "Belanja", "Tegalsari", -7.2624,112.7388,25000),
        new Place("sutos", "Surabaya Town Square", "Lifestyle", "Wonokromo", -7.2933,112.7325,30000),
        new Place("pakuwon", "Pakuwon Mall", "Lifestyle", "Wiyung", -7.2890,112.6745,40000),
        new Place("galaxy", "Galaxy Mall", "Lifestyle", "Mulyorejo", -7.2758,112.7810,35000),
        new Place("zangrandi", "Es Krim Zangrandi", "Kuliner", "Genteng", -7.2648,112.7472,45000),
        new Place("apsari", "Taman Apsari", "Alam", "Genteng", -7.2630,112.7430,0),
        new Place("cakdurasim", "Taman Budaya Jawa Timur", "Budaya", "Genteng", -7.2570,112.7400,0),
        new Place("perahu", "Wisata Perahu Kalimas", "Hiburan", "Genteng", -7.2630,112.7460,20000),
        new Place("blockbuster", "Museum Blockbuster", "Edukasi", "Tambaksari", -7.2610,112.7670,50000),
        new Place("pura", "Pura Segara Kenjeran", "Budaya", "Bulak", -7.2350,112.7930,0),
        new Place("balasklumprik", "Taman Hutan Raya Balas Klumprik", "Alam", "Wiyung", -7.3280,112.6730,0)
    ));
    public static final Place LUNCH=new Place("sateklopo","Sate Klopo Ondomohen Bu Asih","Makan siang","Genteng",-7.2572,112.7469,35000);
    public static final Place DINNER=new Place("rawonsetan","Rawon Setan","Makan malam","Embong Malang",-7.2597,112.7369,40000);
    // Biaya per orang adalah asumsi demonstrasi, bukan harga menu/tiket langsung.
    public static final List<Place> MEALS=Collections.unmodifiableList(Arrays.asList(
        LUNCH,DINNER,
        new Place("pecel", "Pecel dan lauk - kawasan Pucang", "Kuliner", "Gubeng", -7.2820,112.7520,22000),
        new Place("lontong", "Lontong balap - kawasan Kranggan", "Kuliner", "Sawahan", -7.2580,112.7300,25000),
        new Place("rujak", "Rujak cingur - kawasan Genteng", "Kuliner", "Genteng", -7.2590,112.7440,35000),
        new Place("tahu", "Tahu campur - kawasan Kalasan", "Kuliner", "Tambaksari", -7.2600,112.7590,28000),
        new Place("soto", "Soto ayam - kawasan Ambengan", "Kuliner", "Genteng", -7.2515,112.7475,30000),
        new Place("bebek", "Bebek goreng - kawasan Dharmahusada", "Kuliner", "Gubeng", -7.2750,112.7730,45000),
        new Place("seafood", "Seafood - kawasan Kenjeran", "Kuliner", "Bulak", -7.2385,112.7955,85000),
        new Place("restotunjungan", "Restoran - kawasan Tunjungan", "Kuliner", "Genteng", -7.2595,112.7407,75000),
        new Place("restomulyo", "Restoran - kawasan Mulyorejo", "Kuliner", "Mulyorejo", -7.2758,112.7810,85000),
        new Place("restowiyung", "Restoran - kawasan Wiyung", "Kuliner", "Wiyung", -7.2890,112.6745,95000),
        new Place("restogubeng", "Restoran - kawasan Gubeng", "Kuliner", "Gubeng", -7.2700,112.7550,65000),
        new Place("restowonokromo", "Restoran - kawasan Wonokromo", "Kuliner", "Wonokromo", -7.2957,112.7368,60000),
        new Place("nasicampur", "Nasi campur - kawasan Ampel", "Kuliner", "Semampir", -7.2314,112.7420,30000),
        new Place("foodcourt", "Food court - kawasan Pasar Atom", "Kuliner", "Pabean Cantian", -7.2414,112.7415,50000),
        new Place("gendut", "Lontong Balap Pak Gendut - Embong Malang", "Kuliner", "Genteng", -7.2590,112.7360,30000),
        new Place("kalkulator", "Rawon Kalkulator - Taman Bungkul", "Kuliner", "Wonokromo", -7.2914,112.7392,45000),
        new Place("burudy", "Depot Bu Rudy - Dharmahusada", "Kuliner", "Gubeng", -7.2750,112.7730,55000),
        new Place("durasim", "Rujak Cingur Genteng Durasim", "Kuliner", "Genteng", -7.2540,112.7400,45000),
        new Place("paksadi", "Soto Ayam Ambengan Pak Sadi", "Kuliner", "Genteng", -7.2515,112.7475,35000),
        new Place("cakhar", "Soto Ayam Lamongan Cak Har - MERR", "Kuliner", "Sukolilo", -7.2960,112.7840,45000)
    ));
    public static final class Stop {
        public String time, title, detail, placeId;
        public String endTime=""; public int travelMinutes, durationMinutes;
        public int cost;
        public Stop(String time,String title,String detail,String placeId,int cost) {
            this.time=time;this.title=title;this.detail=detail;this.placeId=placeId;this.cost=cost;
        }
        JSONObject toJson() throws JSONException { JSONObject j=new JSONObject(); j.put("time",time);j.put("endTime",endTime);j.put("travelMinutes",travelMinutes);j.put("durationMinutes",durationMinutes);j.put("title",title);j.put("detail",detail);j.put("placeId",placeId);j.put("cost",cost);return j; }
        static Stop fromJson(JSONObject j) { Stop s=new Stop(j.optString("time"),j.optString("title"),j.optString("detail"),j.optString("placeId"),j.optInt("cost"));s.endTime=j.optString("endTime");s.travelMinutes=j.optInt("travelMinutes");s.durationMinutes=j.optInt("durationMinutes");return s; }
    }
    public static final class Plan {
        public String title, prompt, source, insight;
        public String mode="Maksimalkan Budget";
        public TripSchedule.Options options=new TripSchedule.Options();
        public int budget, people, total, food, transport, tickets, reserve, shoppingAllowance;
        public long createdAt;
        public long savedId=-1;
        public final List<Stop> stops=new ArrayList<>();
        public JSONObject toJson() throws JSONException {
            JSONObject j=new JSONObject(); j.put("options",options.toJson());j.put("mode",mode);j.put("title",title);j.put("prompt",prompt);j.put("source",source);j.put("insight",insight);
            j.put("budget",budget);j.put("people",people);j.put("total",total);j.put("food",food);j.put("transport",transport);j.put("tickets",tickets);j.put("reserve",reserve);j.put("shoppingAllowance",shoppingAllowance);j.put("createdAt",createdAt);
            JSONArray a=new JSONArray(); for(Stop s:stops)a.put(s.toJson());j.put("stops",a);return j;
        }
        public static Plan fromJson(JSONObject j) {
            Plan p=new Plan();p.options=TripSchedule.Options.fromJson(j.optJSONObject("options"));p.mode=j.optString("mode","Maksimalkan Budget");p.title=j.optString("title");p.prompt=j.optString("prompt");p.source=j.optString("source");p.insight=j.optString("insight");
            p.budget=j.optInt("budget");p.people=j.optInt("people");p.total=j.optInt("total");p.food=j.optInt("food");p.transport=j.optInt("transport");p.tickets=j.optInt("tickets");p.reserve=j.optInt("reserve");p.shoppingAllowance=j.optInt("shoppingAllowance");p.createdAt=j.optLong("createdAt");
            JSONArray a=j.optJSONArray("stops");if(a!=null)for(int i=0;i<a.length();i++)p.stops.add(Stop.fromJson(a.optJSONObject(i)));if(p.options.inputBudget==0&&!p.stops.isEmpty()){p.options.lunch=hasMeal(p,"Makan siang");p.options.dinner=hasMeal(p,"Makan malam");}return p;
        }
    }
    public static String money(int amount) { return NumberFormat.getCurrencyInstance(new Locale("id","ID")).format(amount).replace(",00", ""); }
    public static Place find(String id) { for(Place p:PLACES)if(p.id.equals(id))return p;for(Place p:MEALS)if(p.id.equals(id))return p;return null; }
    public static boolean meal(Stop s){return s.detail.startsWith("Makan siang")||s.detail.startsWith("Makan malam");}
    public static boolean hasMeal(Plan p,String type){for(Stop s:p.stops)if(s.detail.startsWith(type))return true;return false;}
    public static String signature(Plan p){List<String> ids=new ArrayList<>();for(Stop s:p.stops)if(!meal(s))ids.add(s.placeId);Collections.sort(ids);return String.join("|",ids);}
    public static int parseBudget(String prompt,int fallback){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?i)(?:budget(?:ku)?|uang|anggaran|rp)\\s*(?:rp\\s*)?([0-9]+(?:[.,][0-9]+)*)\\s*(juta|ribu|rb|k)?").matcher(prompt);
        if(!m.find())return fallback;
        try{String raw=m.group(1);String unit=m.group(2);long value;if(unit!=null&&unit.equalsIgnoreCase("juta"))value=Math.round(Double.parseDouble(raw.replace(',','.'))*1000000);else if(unit!=null)value=Math.round(Double.parseDouble(raw.replace(',','.'))*1000);else {value=Long.parseLong(raw.replaceAll("[.,]",""));if(value<1000)value*=1000;}return value>0&&value<=100000000?(int)value:fallback;}catch(Exception e){return fallback;}
    }
    public static Plan make(String prompt,int budget,int people,boolean lunch,boolean dinner,List<String> preferredIds){return make(prompt,budget,people,lunch,dinner,preferredIds,"Maksimalkan Budget",Collections.emptyList());}
    public static Plan make(String prompt,int budget,int people,boolean lunch,boolean dinner,List<String> preferredIds,String mode,List<Plan> history){
        return make(prompt,budget,people,lunch,dinner,preferredIds,mode,history,TripSchedule.Options.infer(prompt));
    }
    public static Plan make(String prompt,int budget,int people,boolean lunch,boolean dinner,List<String> preferredIds,String mode,List<Plan> history,TripSchedule.Options options){
        if(people<1||people>100||budget<=0||budget>100000000)throw new IllegalArgumentException("Budget atau peserta tidak valid");
        options.lunch=lunch;options.dinner=dinner;String q=prompt.toLowerCase(Locale.ROOT);
        boolean shortTrip=q.contains("setengah hari")||q.contains("2 jam")||q.contains("dua jam")||q.contains("3 jam")||q.contains("tiga jam");
        int maxVisits=shortTrip?1:Math.max(1,Math.min(6,(options.end-options.start-(lunch?60:0)-(dinner?60:0))/75));
        if(shortTrip&&lunch&&dinner){Plan p=impossible(prompt,budget,people,mode);p.options=options;p.insight="Durasi singkat tidak cukup untuk jadwal makan siang dan malam. Pilih satu waktu makan atau ubah durasi.";return p;}
        List<Place> candidates=new ArrayList<>();
        for(Place p:PLACES)if(!excluded(p,q)&&TripSchedule.matches(p,options.categories))candidates.add(p);
        List<Place> meals=new ArrayList<>();for(Place p:MEALS)if(!excluded(p,q))meals.add(p);
        java.util.Set<String> signatures=new java.util.HashSet<>();java.util.Map<String,Integer> used=new java.util.HashMap<>();
        for(Plan old:history){if(old==null||old.stops.isEmpty())continue;signatures.add(signature(old));for(Stop s:old.stops)used.put(s.placeId,used.getOrDefault(s.placeId,0)+1);}
        Plan best=null;double bestScore=-Double.MAX_VALUE;boolean bestFresh=false;
        java.util.Random random=new java.util.Random();
        int reserve=budget/10; int transport=TripSchedule.transport(options,people);
        double target=mode.equals("Hemat")?.45:mode.equals("Seimbang")?.82:.96;
        meals.sort(Comparator.comparingInt(x->x.estimatedPrice));
        if(candidates.isEmpty()||((lunch||dinner)&&meals.isEmpty())){Plan p=impossible(prompt,budget,people,mode);p.options=options;return p;}
        for(int attempt=0;attempt<6500;attempt++){
            List<Place> selected=new ArrayList<>();
            int mealPool=attempt<1800?Math.min(5,meals.size()):meals.size();
            Place l=lunch?meals.get(random.nextInt(mealPool)):null, d=dinner?meals.get(random.nextInt(mealPool)):null;
            if(l!=null&&d!=null&&l.id.equals(d.id))continue;
            int food=((l==null?0:l.estimatedPrice)+(d==null?0:d.estimatedPrice))*people;
            int remaining=budget-reserve-transport-food;if(remaining<0)continue;
            int count=1+random.nextInt(maxVisits),ticket=0;double relevance=0;
            List<Place> shuffled=new ArrayList<>(candidates);Collections.shuffle(shuffled,random);if(attempt<1800)shuffled.sort(Comparator.comparingInt(x->x.estimatedPrice));
            // Sample varied combinations; score preferences rather than choosing first catalog entries.
            for(Place place:shuffled){if(selected.size()>=count)break;int price=place.estimatedPrice*people;if(ticket+price>remaining)continue;selected.add(place);ticket+=price;relevance+=relevance(place,q,preferredIds);}
            if(selected.isEmpty()||!TripSchedule.covers(selected,options.categories)||selected.stream().filter(x->TripSchedule.category(x,"Mall & Shopping")).count()>2)continue;
            // Avoid counting the same adjacent complex as separate major visits.
            if(selected.stream().anyMatch(x->x.id.equals("bambu"))&&selected.stream().anyMatch(x->x.id.equals("harmoni")))continue;
            if(selected.stream().anyMatch(x->x.id.equals("ampel"))&&selected.stream().anyMatch(x->x.id.equals("sunan")))continue;
            if(selected.stream().anyMatch(x->x.id.equals("tugu"))&&selected.stream().anyMatch(x->x.id.equals("museum10")))continue;
            List<String> ids=new ArrayList<>();for(Place place:selected)ids.add(place.id);Collections.sort(ids);boolean fresh=!signatures.contains(String.join("|",ids));
            int total=food+ticket+transport+reserve;
            double repeat=0;for(Place place:selected)repeat+=Math.min(3,used.getOrDefault(place.id,0));if(l!=null)repeat+=.5*Math.min(3,used.getOrDefault(l.id,0));if(d!=null)repeat+=.5*Math.min(3,used.getOrDefault(d.id,0));
            // Geographic compactness penalty based on approximate straight-line distances, not routing.
            double spread=0;for(int i=1;i<selected.size();i++)spread+=distance(selected.get(i-1),selected.get(i));
            double mealDistance=0;for(Place place:selected){if(l!=null)mealDistance+=distance(place,l)/selected.size();if(d!=null)mealDistance+=distance(place,d)/selected.size();}
            double namedMeals=(l!=null&&!l.name.contains("kawasan")?1:0)+(d!=null&&!d.name.contains("kawasan")?1:0);
            double score= namedMeals*12-Math.abs(total/(double)budget-target)*120 + relevance/selected.size()*9 + selected.size()*3-repeat*1.8-spread*.65-mealDistance*.8;
            if(mode.equals("Maksimalkan Budget")&&total>=budget*.90&&total<=budget*.98)score+=40;
            if(mode.equals("Hemat"))score-=total/(double)budget*12;
            if(best!=null && (!fresh&&bestFresh || fresh==bestFresh&&score<=bestScore))continue;
            Plan plan=new Plan();plan.options=options;plan.prompt=prompt;plan.budget=budget;plan.people=people;plan.mode=mode;plan.createdAt=System.currentTimeMillis();plan.title=options.categories.isEmpty()?title(q):"Surabaya · "+String.join(" & ",options.categories);plan.source=preferredIds==null?"Rencana lokal dinamis":"Preferensi AI + optimasi lokal";
            plan.food=food;plan.tickets=ticket;plan.reserve=reserve;plan.transport=transport;plan.total=total;
            for(Place place:selected)plan.stops.add(new Stop("",place.name,place.category+" · "+place.area,place.id,place.estimatedPrice*people));
            if(l!=null)plan.stops.add(mealStop(l,"","Makan siang",people));if(d!=null)plan.stops.add(mealStop(d,"","Makan malam",people));
            if(!TripSchedule.arrange(plan))continue;
            plan.insight="Harga, koordinat kawasan, dan jadwal merupakan estimasi demo; cek akses, menu, jam buka dan rute sebelum berangkat. Cadangan bukan pengeluaran. ";
            if(shortTrip)plan.insight+=" Rencana singkat memakai satu kunjungan; durasi perjalanan aktual belum diverifikasi.";
            best=plan;bestScore=score;bestFresh=fresh;
        }
        if(best==null){Plan empty=impossible(prompt,budget,people,mode);empty.options=options;int minimumMeals=0;if(!meals.isEmpty()){if(lunch||dinner)minimumMeals=meals.get(0).estimatedPrice*people;if(lunch&&dinner&&meals.size()>1)minimumMeals+=meals.get(1).estimatedPrice*people;}int base=minimumMeals+transport+reserve;empty.insight="Belum ditemukan kombinasi sesuai kategori dan jam. Anggaran "+money(budget)+" untuk "+people+" orang. Estimasi minimum makan, transportasi dan cadangan: "+money(base)+" (belum termasuk wisata). "+(base>budget?"Anggaran dasar belum cukup. Coba anggaran per orang atau moda lain.":"Coba perluas kategori atau durasi.");return empty;}
        TripSchedule.adjustShopping(best);if(best.total<budget*.90&&mode.equals("Maksimalkan Budget"))best.insight+=" Sisa dana dipertahankan karena pilihan sesuai kategori dan waktu terbatas.";
        if(!bestFresh)best.insight+=" Kombinasi baru yang memenuhi batas belum ditemukan.";
        return best;
    }
    private static Plan impossible(String prompt,int budget,int people,String mode){Plan p=new Plan();p.prompt=prompt;p.budget=budget;p.people=people;p.mode=mode;p.title="Belum ada rencana layak";p.source="Validasi lokal";p.createdAt=System.currentTimeMillis();p.insight="Budget atau preferensi belum memungkinkan rencana dengan pilihan makan, transportasi, dan cadangan. Ubah anggaran atau kebutuhan.";return p;}
    private static Stop mealStop(Place p,String time,String type,int people){return new Stop(time,p.name,type+" · "+money(p.estimatedPrice)+"/orang (estimasi)",p.id,p.estimatedPrice*people);}
    private static double distance(Place a,Place b){return Math.hypot((a.lat-b.lat)*111,(a.lon-b.lon)*110);}
    private static boolean excluded(Place p,String q){String c=p.category.toLowerCase(Locale.ROOT);String name=p.name.toLowerCase(Locale.ROOT);for(String prefix:new String[]{"tidak mau ","nggak mau ","gak mau ","hindari ","sudah pernah ke ","jangan ke "}){int i=q.indexOf(prefix);if(i>=0){String tail=q.substring(i+prefix.length()).split("[,.;]")[0];if(tail.contains(c)||tail.contains(name)||(c.equals("sejarah")&&tail.contains("museum"))||(tail.contains("tugu pahlawan")&&p.id.equals("museum10")))return true;}}return false;}
    private static double relevance(Place p,String q,List<String> ai){String c=p.category.toLowerCase(Locale.ROOT);double score=0;if(q.contains(c))score+=2;if((q.contains("healing")||q.contains("alam")||q.contains("santai"))&&c.equals("alam"))score+=4;if(q.contains("museum")&&(c.equals("sejarah")||c.equals("edukasi")))score+=3;if((q.contains("kuliner")||q.contains("cafe")||q.contains("kafe"))&&(c.equals("kuliner")||c.equals("lifestyle")))score+=3;if(q.contains("belanja")&&c.equals("belanja"))score+=3;if(ai!=null&&ai.contains(p.id))score+=3;return score;}
    private static String title(String q){if(q.contains("healing")||q.contains("alam"))return "Surabaya · Alam & Healing";if((q.contains("sejarah")||q.contains("museum"))&&!q.contains("tidak mau wisata sejarah")&&!q.contains("tidak mau sejarah"))return "Surabaya · Sejarah & Budaya";if(q.contains("kuliner"))return "Surabaya · Kuliner & Lifestyle";if(q.contains("belanja"))return "Surabaya · Belanja & City Walk";return "Jelajah Surabaya";}
    public static List<Place> replacements(Plan plan,Stop stop){List<Place> out=new ArrayList<>();for(Place p:meal(stop)?MEALS:PLACES){if(excluded(p,plan.prompt.toLowerCase(Locale.ROOT))||(!meal(stop)&&!TripSchedule.matches(p,plan.options.categories))||plan.total-plan.shoppingAllowance-stop.cost+p.estimatedPrice*plan.people>plan.budget||!TripSchedule.canEdit(plan,stop,p))continue;boolean used=false;for(Stop s:plan.stops)if(s.placeId.equals(p.id))used=true;if(!used)out.add(p);}out.sort(Comparator.comparingDouble(p->Math.abs(plan.budget*.96-(plan.total-stop.cost+p.estimatedPrice*plan.people))));return out;}
    public static List<Place> additions(Plan plan){List<Place> out=new ArrayList<>();int count=0;for(Stop st:plan.stops)if(!meal(st))count++;String q=plan.prompt.toLowerCase(Locale.ROOT);if(count>=6||q.contains("setengah hari")||q.contains("2 jam")||q.contains("dua jam")||q.contains("3 jam")||q.contains("tiga jam"))return out;
        for(Place p:PLACES){if(excluded(p,q)||!TripSchedule.matches(p,plan.options.categories)||plan.total-plan.shoppingAllowance+p.estimatedPrice*plan.people>plan.budget||!TripSchedule.canEdit(plan,null,p))continue;boolean used=false;for(Stop st:plan.stops)if(st.placeId.equals(p.id))used=true;if(!used)out.add(p);}out.sort(Comparator.comparingDouble(p->Math.abs(plan.budget*.96-(plan.total+p.estimatedPrice*plan.people))));return out;}
    public static void add(Plan plan,Place place){if(!additions(plan).contains(place))throw new IllegalArgumentException("Pilihan tidak valid");String time="";int cost=place.estimatedPrice*plan.people;plan.stops.add(new Stop(time,place.name,place.category+" · "+place.area+" · estimasi kegiatan",place.id,cost));TripSchedule.arrange(plan);plan.tickets+=cost;plan.total+=cost;TripSchedule.adjustShopping(plan);plan.source="Rencana disesuaikan pengguna";}
    public static boolean remove(Plan plan,Stop stop){if(meal(stop)||plan.stops.stream().filter(st->!meal(st)).count()<=1||!TripSchedule.canRemove(plan,stop)||!plan.stops.remove(stop))return false;plan.tickets-=stop.cost;plan.total-=stop.cost;TripSchedule.arrange(plan);TripSchedule.adjustShopping(plan);plan.source="Rencana disesuaikan pengguna";return true;}
    public static void replace(Plan plan,Stop stop,Place p){if(!replacements(plan,stop).contains(p))throw new IllegalArgumentException("Pilihan tidak valid");boolean isMeal=meal(stop);int delta=p.estimatedPrice*plan.people-stop.cost;if(isMeal){plan.food+=delta;stop.detail=(stop.detail.startsWith("Makan siang")?"Makan siang":"Makan malam")+" · "+money(p.estimatedPrice)+"/orang (estimasi)";}else{plan.tickets+=delta;stop.detail=p.category+" · "+p.area+" · estimasi kegiatan";}plan.total+=delta;stop.cost=p.estimatedPrice*plan.people;stop.title=p.name;stop.placeId=p.id;TripSchedule.arrange(plan);TripSchedule.adjustShopping(plan);plan.source="Rencana disesuaikan pengguna";}
}
