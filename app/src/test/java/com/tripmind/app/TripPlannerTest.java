package com.tripmind.app;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.*;

public class TripPlannerTest {
    private void valid(TripPlanner.Plan p){
        assertTrue(p.total<=p.budget);assertTrue(p.total>=0);
        assertEquals(p.total,p.food+p.tickets+p.transport+p.reserve+p.shoppingAllowance);
        int food=0,tickets=0;Set<String> ids=new HashSet<>();
        for(TripPlanner.Stop s:p.stops){assertTrue(ids.add(s.placeId));if(TripPlanner.meal(s))food+=s.cost;else tickets+=s.cost;}
        assertEquals(p.food,food);assertEquals(p.tickets,tickets);
    }
    @Test public void budget300kAndAlternatives(){
        List<TripPlanner.Plan> history=new ArrayList<>();Set<String> seen=new HashSet<>();
        for(int i=0;i<6;i++){
            TripPlanner.Plan p=TripPlanner.make("Aku punya uang 300 include makan siang dan malam",300000,1,true,true,null,"Maksimalkan Budget",history);
            valid(p);assertFalse(p.stops.isEmpty());assertTrue(TripPlanner.hasMeal(p,"Makan siang"));assertTrue(TripPlanner.hasMeal(p,"Makan malam"));
            assertTrue(p.total>=270000);assertTrue(seen.add(TripPlanner.signature(p)));history.add(p);
        }
    }
    @Test public void impossibleBudgetAndDuration(){
        TripPlanner.Plan p=TripPlanner.make("Jalan-jalan",20000,1,true,true,null);
        valid(p);assertTrue(p.stops.isEmpty());
        assertTrue(TripPlanner.make("2 jam",300000,1,true,true,null).stops.isEmpty());
    }
    @Test public void inputAndGroupBudget(){
        assertEquals(300000,TripPlanner.parseBudget("Aku punya uang 300 include makan siang dan malam",100000));
        assertEquals(150000,TripPlanner.parseBudget("budget Rp 150.000",100000));
        assertEquals(1500000,TripPlanner.parseBudget("budget 1,5 juta",100000));
        for(String mode:new String[]{"Hemat","Seimbang","Maksimalkan Budget"})valid(TripPlanner.make("wisata",300000,2,true,true,null,mode,Collections.emptyList()));
    }
    @Test public void categoryExclusion(){
        TripPlanner.Plan p=TripPlanner.make("Aku tidak mau wisata sejarah, aku mau alam",300000,1,true,true,null);
        valid(p);assertFalse(p.stops.isEmpty());assertTrue(p.stops.stream().noneMatch(s->TripPlanner.find(s.placeId).category.equals("Sejarah")));
    }
    @Test public void replacingOnlyOneStopKeepsBudgetValid(){
        TripPlanner.Plan p=TripPlanner.make("wisata",300000,1,true,true,null);
        TripPlanner.Stop stop=p.stops.stream().filter(TripPlanner::meal).findFirst().get();
        List<TripPlanner.Place> choices=TripPlanner.replacements(p,stop);assertFalse(choices.isEmpty());
        int previousCount=p.stops.size();TripPlanner.replace(p,stop,choices.get(0));valid(p);assertEquals(previousCount,p.stops.size());
    }
}
