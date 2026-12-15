package uz.karnod.krestiknolik;

import android.app.*;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.view.*;
import android.view.GestureDetector;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.net.Uri;
import java.util.*;

public class MainActivity extends Activity {
    private TextToSpeech tts;
    private boolean ttsReady=false, gameOver=false, computerMode=true;
    private String lang="ru", turn="X", screen="menu";
    private final String[] cells=new String[9];
    private Button[] squares=new Button[9];
    private TextView status;
    private Spinner languageSpinner, uzVoiceSpinner, ruVoiceSpinner;
    private final Map<String,List<Voice>> voicesByLang=new HashMap<>();
    private final Map<String,String> selectedVoice=new HashMap<>();
    private LinearLayout root;
    private int focusIndex=0;
    private GestureDetector gameGestures;

    @Override public void onCreate(Bundle b){super.onCreate(b);Arrays.fill(cells,"");buildMenu();initTts();}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    private TextView text(String s,int z,int c,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private Button action(String s){Button b=new Button(this);b.setText(s);b.setTextSize(17);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackground(bg(0xff5146d8,16));b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setMinHeight(dp(58));return b;}
    private void base(String pageTitle){
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setBackgroundColor(0xff10152b);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(18),dp(18),dp(24));sc.addView(root);setContentView(sc);
        TextView title=text(pageTitle,25,Color.WHITE,true);title.setGravity(Gravity.CENTER);root.addView(title,new LinearLayout.LayoutParams(-1,dp(62)));
        TextView brand=text("KARNOD  •  KO‘ZI OJIZLAR UCHUN",13,0xffbfc7ff,true);brand.setGravity(Gravity.CENTER);root.addView(brand);root.addView(gap(18));
    }
    private void buildMenu(){
        screen="menu";base("✦  KRESTIK-NOLIK  ✦");
        addMenu("Играть с компьютером",()->{computerMode=true;newGame();buildGame();});
        addMenu("Играть вдвоём на одном телефоне",()->{computerMode=false;newGame();buildGame();});
        addMenu("Играть через Bluetooth",()->new AlertDialog.Builder(this).setTitle("Bluetooth").setMessage("Bluetooth-режим будет добавлен отдельным обновлением.").setPositiveButton("OK",null).show());
        addMenu("Настройки",()->buildSettings());
        addMenu("Правила игры",()->showInfo("Правила","Соберите три крестика или нолика в один ряд: по горизонтали, вертикали или диагонали. Для выбора клетки используйте свайпы TalkBack и двойное касание."));
        addMenu("О разработчике",()->showDeveloper());
        TextView foot=text("Версия 1.1  •  Разработчик KARNOD",13,0xffbdc5e8,false);foot.setGravity(Gravity.CENTER);root.addView(gap(16));root.addView(foot);
        speak("Главное меню. Выберите раздел.");
    }
    private void addMenu(String label,Runnable run){Button b=action(label);b.setOnClickListener(v->run.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(5),0,dp(5));root.addView(b,p);}
    private void showInfo(String title,String message){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK",null).show();}
    private void showDeveloper(){new AlertDialog.Builder(this).setTitle("Разработчик").setMessage("KARNOD\nTelegram: https://t.me/karnod55").setPositiveButton("Открыть Telegram",(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/karnod55")));}catch(Exception e){}}).setNegativeButton("Закрыть",null).show();}
    private void buildSettings(){
        screen="settings";base("НАСТРОЙКИ");
        root.addView(text("Язык интерфейса и озвучивания",16,Color.WHITE,true));
        languageSpinner=new Spinner(this);languageSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Русский","O‘zbekcha"}));languageSpinner.setSelection(lang.equals("ru")?0:1);root.addView(languageSpinner);
        languageSpinner.setOnItemSelectedListener(new SimpleSelect(()->{lang=languageSpinner.getSelectedItemPosition()==0?"ru":"uz";speak(lang.equals("ru")?"Язык изменён":"Til o‘zgartirildi");}));
        root.addView(gap(12));root.addView(text("Голос узбекского языка",15,Color.WHITE,true));uzVoiceSpinner=new Spinner(this);root.addView(uzVoiceSpinner);
        root.addView(gap(8));root.addView(text("Голос русского языка",15,Color.WHITE,true));ruVoiceSpinner=new Spinner(this);root.addView(ruVoiceSpinner);
        if(ttsReady)loadVoices();
        root.addView(gap(18));addMenu("Назад в меню",()->buildMenu());
    }
    private void buildGame(){
        screen="game";base("✦  KRESTIK-NOLIK  ✦");
        status=text(tr("Игра началась. Ваш ход — крестики.","O‘yin boshlandi. Siz krestikdasiz."),18,Color.WHITE,true);status.setGravity(Gravity.CENTER);status.setPadding(dp(12),dp(14),dp(12),dp(14));status.setBackground(bg(0xff202947,16));root.addView(status,new LinearLayout.LayoutParams(-1,-2));root.addView(gap(14));
        gameGestures=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
            @Override public boolean onDown(MotionEvent e){return true;}
            @Override public boolean onFling(MotionEvent e1,MotionEvent e2,float velocityX,float velocityY){
                float dx=e2.getX()-e1.getX();
                if(Math.abs(dx)>dp(45) && Math.abs(dx)>Math.abs(e2.getY()-e1.getY())){
                    focusIndex=Math.max(0,Math.min(8,focusIndex+(dx<0?1:-1)));
                    speak(cellDescription(focusIndex));
                    for(int j=0;j<9;j++)squares[j].setBackground(bg(j==focusIndex?0xff6658df:0xff394a78,15));
                    return true;
                }
                return false;
            }
            @Override public boolean onDoubleTap(MotionEvent e){play(focusIndex);return true;}
        });
        GridLayout board=new GridLayout(this);board.setColumnCount(3);board.setRowCount(3);board.setPadding(dp(4),dp(4),dp(4),dp(4));board.setBackground(bg(0xff28345b,22));
        for(int i=0;i<9;i++){
            final int index=i;Button b=new Button(this);squares[i]=b;b.setText("·");b.setTextSize(38);b.setTypeface(null,Typeface.BOLD);b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setBackground(bg(0xff394a78,15));
            b.setContentDescription(cellDescription(i));b.setFocusable(true);b.setFocusableInTouchMode(true);b.setClickable(true);b.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            b.setOnClickListener(null);
            b.setOnTouchListener((v,event)->{
                if(event.getAction()==MotionEvent.ACTION_DOWN) focusIndex=index;
                return gameGestures!=null && gameGestures.onTouchEvent(event);
            });
            GridLayout.LayoutParams p=new GridLayout.LayoutParams();p.width=0;p.height=dp(104);p.columnSpec=GridLayout.spec(i%3,1,1f);p.rowSpec=GridLayout.spec(i/3);p.setMargins(dp(4),dp(4),dp(4),dp(4));board.addView(b,p);
        }
        board.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);root.addView(board,new LinearLayout.LayoutParams(-1,-2));root.addView(gap(12));
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.HORIZONTAL);
        Button restart=action(tr("Новая игра","Yangi o‘yin"));restart.setOnClickListener(v->newGame());Button read=action(tr("Озвучить поле","Doskani o‘qi"));read.setOnClickListener(v->readBoard());
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1);bp.setMargins(dp(3),0,dp(3),0);actions.addView(restart,bp);actions.addView(read,bp);root.addView(actions);
        root.addView(gap(12));addMenu(tr("В главное меню","Bosh menyuga"),()->buildMenu());
        focusIndex=0;
        squares[0].setBackground(bg(0xff6658df,15));
        speak(tr("Игровое поле. Свайп вправо — следующая клетка, свайп влево — предыдущая. Двойное касание ставит знак.","O‘yin maydoni. O‘ngga surish — keyingi katak, chapga surish — oldingi katak. Ikki marta tegish belgini qo‘yadi."));
        squares[0].announceForAccessibility(cellDescription(0));
    }
    private View gap(int h){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h)));return v;}
    private String tr(String ru,String uz){return lang.equals("ru")?ru:uz;}
    private String cellDescription(int i){return tr("Строка "+(i/3+1)+", столбец "+(i%3+1)+", клетка "+(i+1)+", "+(cells[i].isEmpty()?"пустая":cells[i].equals("X")?"крестик":"нолик"),(i+1)+"-katak, "+(cells[i].isEmpty()?"bo‘sh":cells[i].equals("X")?"krestik":"nol"));}
    private void initTts(){tts=new TextToSpeech(this,code->{if(code==TextToSpeech.SUCCESS){ttsReady=true;loadVoices();tts.setLanguage(new Locale("ru"));speak("Добро пожаловать!");}});}
    private void loadVoices(){
        if(tts==null)return;Set<Voice> all=tts.getVoices();for(String l:new String[]{"uz","ru"}){List<Voice> list=new ArrayList<>();if(all!=null)for(Voice v:all)if(v.getLocale().getLanguage().equals(l))list.add(v);list.sort(Comparator.comparing(Voice::getName));voicesByLang.put(l,list);}
        if(uzVoiceSpinner!=null)fillVoiceSpinner(uzVoiceSpinner,"uz");if(ruVoiceSpinner!=null)fillVoiceSpinner(ruVoiceSpinner,"ru");
    }
    private void fillVoiceSpinner(Spinner s,String l){List<Voice> list=voicesByLang.get(l);List<String> names=new ArrayList<>();if(list==null||list.isEmpty())names.add("Голос не найден в телефоне");else for(Voice v:list)names.add(v.getName()+(v.isNetworkConnectionRequired()?" • internet":""));s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));s.setEnabled(list!=null&&!list.isEmpty());s.setOnItemSelectedListener(new SimpleSelect(()->{if(list!=null&&!list.isEmpty())selectedVoice.put(l,list.get(s.getSelectedItemPosition()).getName());}));}
    private void applyVoice(){if(!ttsReady)return;List<Voice> list=voicesByLang.get(lang);String n=selectedVoice.get(lang);if(list!=null)for(Voice v:list)if(v.getName().equals(n)){tts.setVoice(v);return;}tts.setLanguage(new Locale(lang));}
    private void speak(String s){if(!ttsReady)return;applyVoice();tts.speak(s,TextToSpeech.QUEUE_FLUSH,null,"karnod-"+System.currentTimeMillis());}
    private void play(int i){if(gameOver||!cells[i].isEmpty()){speak(tr("Эта клетка занята. Выберите другую.","Bu katak band."));return;}String mark=computerMode?"X":turn;put(i,mark);if(checkEnd())return;if(computerMode){int m=findMove();if(m>=0){put(m,"O");checkEnd();}}else{turn=turn.equals("X")?"O":"X";String s=tr(turn.equals("X")?"Ход крестиков.":"Ход ноликов.",turn.equals("X")?"Navbat krestikda.":"Navbat nolda.");status.setText(s);speak(s);}}
    private void put(int i,String mark){cells[i]=mark;squares[i].setText(mark.equals("X")?"✕":"◯");squares[i].setTextColor(mark.equals("X")?0xffffd166:0xff70e1d1);squares[i].setContentDescription(cellDescription(i));squares[i].announceForAccessibility(cellDescription(i));status.setText(tr("В клетку "+(i+1)+" поставлен "+(mark.equals("X")?"крестик":"нолик")+"."," "+(i+1)+"-katakka belgi qo‘yildi."));speak(status.getText().toString());}
    private int findMove(){int[] a={4,0,2,6,8,1,3,5,7};for(int i:a)if(cells[i].isEmpty())return i;return -1;}
    private boolean checkEnd(){String win=null;int[][] a={{0,1,2},{3,4,5},{6,7,8},{0,3,6},{1,4,7},{2,5,8},{0,4,8},{2,4,6}};for(int[] x:a)if(!cells[x[0]].isEmpty()&&cells[x[0]].equals(cells[x[1]])&&cells[x[1]].equals(cells[x[2]])){win=cells[x[0]];break;}String m;if(win!=null){gameOver=true;m=tr(win.equals("X")?"Поздравляем! Вы выиграли!":"Компьютер победил.",win.equals("X")?"Tabriklaymiz! Siz yutdingiz!":"Kompyuter yutdi.");}else{boolean full=true;for(String c:cells)if(c.isEmpty())full=false;if(full){gameOver=true;m=tr("Ничья!","Durrang!");}else return false;}status.setText(m);speak(m);return true;}
    private void newGame(){Arrays.fill(cells,"");gameOver=false;turn="X";if(screen.equals("game")){for(int i=0;i<9;i++){squares[i].setText("·");squares[i].setTextColor(Color.WHITE);squares[i].setContentDescription(cellDescription(i));}status.setText(tr("Новая игра. Ваш ход — крестики.","Yangi o‘yin. Siz krestik bilan boshlaysiz."));speak(status.getText().toString());}}
    private void readBoard(){StringBuilder b=new StringBuilder(tr("Игровое поле. ","Doska. "));for(int i=0;i<9;i++)b.append(cellDescription(i)).append(". ");speak(b.toString());}
    @Override public void onBackPressed(){if(screen.equals("game")||screen.equals("settings"))buildMenu();else super.onBackPressed();}
    @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
    private class SimpleSelect implements AdapterView.OnItemSelectedListener{private final Runnable r;SimpleSelect(Runnable r){this.r=r;}public void onItemSelected(AdapterView<?>p,View v,int pos,long id){r.run();}public void onNothingSelected(AdapterView<?>p){}}
}