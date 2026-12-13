package dev.drift.home;

import android.content.*;
import android.provider.*;
import android.view.View;
import android.widget.TextView;
import java.math.*;
import java.util.*;
import java.util.regex.*;

final class Commands {
    static final Pattern convert=Pattern.compile("([+-]?[0-9.]+) *([a-z]+) +(to|in) +([a-z]+)");
    static final String[][] units={{"mm","cm","m","km","in","ft","mi"},{"g","kg","lb","oz"},{"sec","min","hr","day"}};
    static final double[][] factors={{.001,.01,1,1000,.0254,.3048,1609.344},{1,1000,453.59237,28.349523125},{1,60,3600,86400}};
    static String format(double value){
        if(!Double.isFinite(value))return null;
        return BigDecimal.valueOf(value).round(new MathContext(12)).stripTrailingZeros().toPlainString();
    }
    static String answer(String term){
        if(term.length()>80)return null;
        try{
            Matcher m=convert.matcher(term);
            if(m.matches()){
                for(int i=0;i<units.length;i++){
                    List<String> group=Arrays.asList(units[i]);
                    int from=group.indexOf(m.group(2)),to=group.indexOf(m.group(4));
                    if(from>=0 && to>=0)
                        return format(Double.parseDouble(m.group(1))*factors[i][from]/factors[i][to])+" "+m.group(4);
                }
            }
            String input=term.replace(" ","").replace('×','*').replace('÷','/').replace('−','-');
            if(!input.matches("[0-9.+*/()-]+")||!input.matches(".+[+*/-].+"))return null;
            MathParser parser=new MathParser(input);
            double value=parser.sum();
            return parser.i==input.length()?format(value):null;
        }catch(IllegalArgumentException ignored){return null;}
    }
    static final class MathParser {
        final String s;
        int i;
        MathParser(String input){s=input;}
        boolean eat(char c){if(i<s.length()&&s.charAt(i)==c){i++;return true;}return false;}
        double sum(){
            double a=product();
            while(true)if(eat('+'))a+=product();else if(eat('-'))a-=product();else return a;
        }
        double product(){
            double a=atom();
            while(true)if(eat('*'))a*=atom();else if(eat('/'))a/=atom();else return a;
        }
        double atom(){
            if(eat('-'))return -atom();
            if(eat('(')){double v=sum();if(!eat(')'))throw new IllegalArgumentException();return v;}
            int start=i;
            while(i<s.length()&&"0123456789.".indexOf(s.charAt(i))>=0)i++;
            return Double.parseDouble(s.substring(start,i));
        }
    }
    static boolean show(Home h,TextView view,String term){
        String answer=answer(term);
        String name;
        Runnable run;
        if(answer!=null){
            name=answer+"     ·     Copy";
            run=()->{
                h.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Result",answer));
                h.say("Copied");
            };
        }else if(term.equals("wifi")||term.equals("wi-fi")){
            name="Wi-Fi settings";run=()->h.open(new Intent(Settings.ACTION_WIFI_SETTINGS));
        }else if(term.equals("bluetooth")){
            name="Bluetooth settings";run=()->h.open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
        }else if(term.equals("note")||term.equals("scratchpad")){
            name="Open scratchpad";run=h.studio::scratchpad;
        }else if(term.equals("wallpaper")){
            name="Wallpaper studio";run=h.studio::show;
        }else if(term.equals("alarm")){
            name="Show alarms";run=()->h.open(new Intent(AlarmClock.ACTION_SHOW_ALARMS));
        }else if(term.matches("[1-9][0-9]{0,2} *(min|minutes)")){
            int minutes=Integer.parseInt(term.split("[^0-9]")[0]);
            name="Set a "+minutes+" minute timer";
            run=()->h.open(new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH,minutes*60));
        }else if(term.equals("focus")||term.equals("night")||term.equals("everyday")){
            int mode=term.equals("focus")?1:term.equals("night")?2:0;
            name="Switch to "+Modes.names[mode];
            run=()->{
                h.prefs.edit().putBoolean("automatic",false).apply();
                h.change(l->Modes.activate(l,mode),false);h.settle(false,false);
            };
        }else{
            view.setVisibility(View.GONE);return false;
        }
        view.setVisibility(View.VISIBLE);view.setText(name);view.setTextColor(h.accent);
        view.setBackground(h.pill(0x20ffffff,20));h.press(view,run);
        return true;
    }
}
