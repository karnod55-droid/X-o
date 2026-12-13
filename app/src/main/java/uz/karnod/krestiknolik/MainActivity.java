package uz.karnod.krestiknolik;

import android.app.Activity;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import java.util.*;

public class MainActivity extends Activity {
    private TextToSpeech tts;
    private boolean ttsReady=false;
    private String lang="uz";
    private final String[] cells=new String[9];
    private Button[] squares=new Button[9];
    private TextView status;
    private Spinner languageSpinner, uzVoiceSpinner, ruVoiceSpinner;
    private final Map<String,List<Voice>> voicesByLang=new HashMap<>();
    private final Map<String,String> selectedVoice=new HashMap<>();
    private boolean gameOver=false;
    private boolean computerMode=true;
    private String turn="X";
    private LinearLayout root;

    @Override public void onCreate(Bundle b){ super.onCreate(b); Arrays.fill(cells,""); buildUi(); initTts(); }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(int color,int radius){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private TextView text(String s,int size,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(null,Typeface.BOLD); return t; }
    private Button action(String s){ Button b=new Button(this); b.setText(s); b.setTextSize(16); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setBackground(bg(0xff5146d8,16)); b.setPadding(dp(12),dp(8),dp(12),dp(8)); return b; }

    private void buildUi(){
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(0xff10152b);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(18),dp(18),dp(18),dp(24)); scroll.addView(root); setContentView(scroll);
        TextView title=text("✦  KRESTIK-NOLIK  ✦",25,Color.WHITE,true); title.setGravity(Gravity.CENTER); root.addView(title,new LinearLayout.LayoutParams(-1,dp(58)));
        TextView subtitle=text("KARNOD  •  KO‘ZI OJIZLAR UCHUN",13,0xffbfc7ff,true); subtitle.setGravity(Gravity.CENTER); root.addView(subtitle);
        root.addView(gap(16));
        status=text(tr("O‘yin boshlandi. Siz X belgisidasiz.","Игра началась. Вы играете крестиками."),18,Color.WHITE,true); status.setGravity(Gravity.CENTER); status.setPadding(dp(12),dp(14),dp(12),dp(14)); status.setBackground(bg(0xff202947,16)); root.addView(status,new LinearLayout.LayoutParams(-1,-2));
        root.addView(gap(14));
        GridLayout board=new GridLayout(this); board.setColumnCount(3); board.setRowCount(3); board.setPadding(dp(4),dp(4),dp(4),dp(4)); board.setBackground(bg(0xff28345b,22));
        for(int i=0;i<9;i++){ final int index=i; Button b=new Button(this); squares[i]=b; b.setText("·"); b.setTextSize(38); b.setTypeface(null,Typeface.BOLD); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setBackground(bg(0xff394a78,15)); b.setContentDescription(cellDescription(i)); b.setOnClickListener(v->play(index)); GridLayout.LayoutParams p=new GridLayout.LayoutParams(); p.width=0; p.height=dp(104); p.columnSpec=GridLayout.spec(i%3,1,1f); p.rowSpec=GridLayout.spec(i/3); p.setMargins(dp(4),dp(4),dp(4),dp(4)); board.addView(b,p); }
        root.addView(board,new LinearLayout.LayoutParams(-1,-2)); root.addView(gap(12));
        LinearLayout buttons=new LinearLayout(this); buttons.setOrientation(LinearLayout.HORIZONTAL); buttons.setGravity(Gravity.CENTER); Button restart=action(tr("Yangi o‘yin","Новая игра")); restart.setOnClickListener(v->newGame()); Button read=action(tr("Doskani o‘qi","Озвучить поле")); read.setOnClickListener(v->readBoard()); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1); bp.setMargins(dp(3),0,dp(3),0); buttons.addView(restart,bp); buttons.addView(read,bp); root.addView(buttons);
        root.addView(gap(18));
        TextView settings=text(tr("OVOZ VA TIL SOZLAMALARI","НАСТРОЙКИ ЯЗЫКА И ГОЛОСА"),16,0xffd8dcff,true); root.addView(settings);
        root.addView(gap(5));
        languageSpinner=new Spinner(this); languageSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"O‘zbekcha","Русский"})); languageSpinner.setOnItemSelectedListener(new SimpleSelect(()->{lang=languageSpinner.getSelectedItemPosition()==0?"uz":"ru"; refreshTexts(); speak(tr("Til o‘zgartirildi","Язык изменён"));})); root.addView(languageSpinner);
        root.addView(gap(6));
        root.addView(text(tr("O‘zbek tili ovozi","Голос узбекского языка"),14,Color.WHITE,false)); uzVoiceSpinner=new Spinner(this); root.addView(uzVoiceSpinner);
        root.addView(gap(6)); root.addView(text(tr("Rus tili ovozi","Голос русского языка"),14,Color.WHITE,false)); ruVoiceSpinner=new Spinner(this); root.addView(ruVoiceSpinner);
        root.addView(gap(10));
        CheckBox mode=new CheckBox(this); mode.setText(tr("Kompyuterga qarshi o‘ynash","Играть против компьютера")); mode.setTextColor(Color.WHITE); mode.setButtonTintList(android.content.res.ColorStateList.valueOf(0xffaaa2ff)); mode.setChecked(true); mode.setOnCheckedChangeListener((v,c)->{computerMode=c;newGame();}); root.addView(mode);
        TextView foot=text(tr("Katakni bosing. Har bir yurish va natija ovoz chiqarib aytiladi. Ovozli yordamchi TalkBack’dan mustaqil ishlaydi.","Нажимайте на клетку. Каждый ход и результат озвучиваются. Голосовой помощник работает независимо от TalkBack."),13,0xffbdc5e8,false); foot.setPadding(0,dp(14),0,0); root.addView(foot);
    }
    private View gap(int h){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h)));return v;}
    private String tr(String uz,String ru){return lang.equals("uz")?uz:ru;}
    private String cellDescription(int i){return tr((i+1)+"-katak, "+(cells[i].isEmpty()?"bo‘sh":cells[i].equals("X")?"krestik":"nol"),"Клетка "+(i+1)+", "+(cells[i].isEmpty()?"пустая":cells[i].equals("X")?"крестик":"нолик"));}
    private void initTts(){ tts=new TextToSpeech(this,code->{if(code==TextToSpeech.SUCCESS){ttsReady=true; loadVoices(); tts.setLanguage(new Locale("uz")); speak(tr("Xush kelibsiz! O‘yin tayyor.","Добро пожаловать! Игра готова."));}}); }
    private void loadVoices(){
        Set<Voice> all=tts.getVoices(); for(String l:new String[]{"uz","ru"}){List<Voice> list=new ArrayList<>(); if(all!=null)for(Voice v:all)if(v.getLocale().getLanguage().equals(l))list.add(v); list.sort(Comparator.comparing(Voice::getName)); voicesByLang.put(l,list);}
        fillVoiceSpinner(uzVoiceSpinner,"uz"); fillVoiceSpinner(ruVoiceSpinner,"ru");
    }
    private void fillVoiceSpinner(Spinner spinner,String l){List<Voice> list=voicesByLang.get(l); List<String> names=new ArrayList<>(); if(list==null||list.isEmpty())names.add(tr("Telefoningizda bu til ovozi topilmadi","Голос этого языка не найден на телефоне")); else for(Voice v:list)names.add(v.getName()+(v.isNetworkConnectionRequired()?" • internet":"")); spinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names)); spinner.setEnabled(list!=null&&!list.isEmpty()); spinner.setOnItemSelectedListener(new SimpleSelect(()->{if(list!=null&&!list.isEmpty())selectedVoice.put(l,list.get(spinner.getSelectedItemPosition()).getName());})); }
    private void applyVoice(){if(!ttsReady)return;String l=lang;List<Voice> list=voicesByLang.get(l);String name=selectedVoice.get(l);if(list!=null)for(Voice v:list)if(v.getName().equals(name)){tts.setVoice(v);return;}tts.setLanguage(new Locale(l.equals("uz")?"uz":"ru"));}
    private void speak(String s){if(!ttsReady)return;applyVoice();tts.speak(s,TextToSpeech.QUEUE_FLUSH,null,"game-"+System.currentTimeMillis());}
    private void play(int i){if(gameOver||!cells[i].isEmpty()){speak(tr("Bu katak band. Boshqa katakni tanlang.","Эта клетка занята. Выберите другую."));return;}String mark=computerMode?"X":turn;put(i,mark);if(checkEnd())return;if(computerMode){int move=findMove();if(move>=0){put(move,"O");checkEnd();}}else{turn=turn.equals("X")?"O":"X";String next=tr(turn.equals("X")?"Navbat krestikda.":"Navbat nolda.",turn.equals("X")?"Ход крестиков.":"Ход ноликов.");status.setText(next);speak(next);}}
    private void put(int i,String mark){cells[i]=mark;squares[i].setText(mark.equals("X")?"✕":"◯");squares[i].setTextColor(mark.equals("X")?0xffffd166:0xff70e1d1);squares[i].setContentDescription(cellDescription(i));squares[i].announceForAccessibility(cellDescription(i));String s=tr((i+1)+"-katakka "+(mark.equals("X")?"krestik":"nol")+" qo‘yildi.","В клетку "+(i+1)+" поставлен "+(mark.equals("X")?"крестик":"нолик")+".");status.setText(s);speak(s);}
    private int findMove(){int[] order={4,0,2,6,8,1,3,5,7};for(int i:order)if(cells[i].isEmpty())return i;return -1;}
    private boolean checkEnd(){String win=null;int[][] lines={{0,1,2},{3,4,5},{6,7,8},{0,3,6},{1,4,7},{2,5,8},{0,4,8},{2,4,6}};for(int[] a:lines)if(!cells[a[0]].isEmpty()&&cells[a[0]].equals(cells[a[1]])&&cells[a[1]].equals(cells[a[2]])){win=cells[a[0]];break;}String msg;if(win!=null){gameOver=true;msg=tr(win.equals("X")?"Tabriklaymiz! Siz yutdingiz!":"Kompyuter yutdi.",win.equals("X")?"Поздравляем! Вы выиграли!":"Компьютер победил.");}else{boolean full=true;for(String c:cells)if(c.isEmpty())full=false;if(full){gameOver=true;msg=tr("Durrang!","Ничья!");}else return false;}status.setText(msg);speak(msg);return true;}
    private void newGame(){Arrays.fill(cells,"");gameOver=false;turn="X";for(int i=0;i<9;i++){squares[i].setText("·");squares[i].setTextColor(Color.WHITE);squares[i].setContentDescription(cellDescription(i));}String s=tr("Yangi o‘yin. Siz krestik bilan boshlaysiz.","Новая игра. Вы начинаете крестиками.");status.setText(s);speak(s);}
    private void readBoard(){StringBuilder b=new StringBuilder(tr("Doska. ","Игровое поле. "));for(int i=0;i<9;i++)b.append(cellDescription(i)).append(". ");speak(b.toString());}
    private void refreshTexts(){status.setText(tr("Til o‘zgartirildi. O‘yin davom etmoqda.","Язык изменён. Игра продолжается."));}
    @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
    private class SimpleSelect implements AdapterView.OnItemSelectedListener{private final Runnable r;SimpleSelect(Runnable r){this.r=r;}public void onItemSelected(AdapterView<?>p,View v,int pos,long id){r.run();}public void onNothingSelected(AdapterView<?>p){}}
}
