package starlight;

import arc.Core;
import arc.Events;
import arc.math.Mathf;
import arc.scene.ui.TextButton;
import arc.scene.ui.layout.Table;
import mindustry.game.Difficulty;
import mindustry.ui.Styles;
import mindustry.ai.WaveSpawner;
import mindustry.content.StatusEffects;
import mindustry.game.EventType.*;
import mindustry.game.SpawnGroup;
import mindustry.gen.Call;

import static mindustry.Vars.*;

/** Global PvE option. Keep the five native campaign presets and authored spawn groups intact. */
final class Legendary{
    private static final String key="starlight-legendary", base=key+"-base-health";
    private static LegendarySpawner extra;
    private static WaveSpawner original;

    static void install(){
        if(!headless)Events.on(ClientLoadEvent.class,e->{
            ui.settings.game.checkPref(key,false,Legendary::changed);
            ui.campaignRules.shown(Legendary::installChoice);
            // The base dialog recreates its entire content on resize.
            Events.on(ResizeEvent.class,event->{
                if(ui.campaignRules.isShown())installChoice();
            });
            // Vanilla reapplies the selected planet preset when the dialog closes.
            ui.campaignRules.hidden(()->{if(state.isGame())apply(true);});
        });
        Events.on(PlayEvent.class,e->apply(false));
        Events.on(SaveLoadEvent.class,e->{if(!e.isMap)apply(false);});
        Events.on(ResetEvent.class,e->restoreSpawner());
    }

    private static void installChoice(){
        var content=ui.campaignRules.cont;
        if(content.find(key)!=null)return;
        TextButton last=content.find(e->e instanceof TextButton b && b.getStyle()==Styles.flatTogglet &&
            b.getText().toString().equals(Difficulty.eradication.localized()));
        if(last==null || !(last.parent instanceof Table row) || last.getButtonGroup()==null)return;
        var group=last.getButtonGroup();
        // Read the planet's initial selection once. Vanilla's per-frame checked
        // callbacks would otherwise select it again while Legendary is active.
        row.act(0f);
        float width=Core.graphics.isPortrait()?140f:140f*Difficulty.all.length/(Difficulty.all.length+1);
        for(var child:row.getChildren()){
            if(child instanceof TextButton button && button.getButtonGroup()==group){
                row.getCell(button).width(width);
                button.update(null);
                button.clicked(()->{if(enabled())changed(false);});
            }
        }
        var legendary=row.button("@difficulty.starlight-legendary",Styles.flatTogglet,()->{
            if(!enabled())changed(true);
        }).width(width).tooltip("@setting."+key+".description").get();
        legendary.name=key;
        group.add(legendary);
        if(enabled())legendary.setChecked(true);
        row.invalidateHierarchy();
    }

    static boolean active(){
        return state.rules.tags.containsKey(base);
    }

    private static boolean enabled(){
        return Core.settings.getBool(key,false);
    }

    private static void changed(boolean on){
        Core.settings.put(key,on);
        if(state.isGame())apply(true);
    }

    private static void restoreSpawner(){
        if(original!=null && spawner==extra)spawner=original;
        original=null;
    }

    private static void apply(boolean sync){
        if(net.client())return;
        var rules=state.rules;
        boolean active=enabled() && !rules.editor && !rules.pvp && rules.waveTeam!=rules.defaultTeam;
        if(!active && !rules.tags.containsKey(base)){
            restoreSpawner();
            return;
        }
        var team=rules.teams.get(rules.waveTeam);
        if(active){
            if(!rules.tags.containsKey(base))rules.tags.put(base,Float.toString(team.unitHealthMultiplier));
            float baseline=state.isCampaign()?1f:rules.tags.getFloat(base,1f);
            team.unitHealthMultiplier=baseline*2.5f;
            if(extra==null || spawner!=extra){
                original=spawner;
                if(extra==null)extra=new LegendarySpawner();
                spawner=extra;
                extra.reset();
            }
        }else{
            team.unitHealthMultiplier=state.isCampaign()?state.getPlanet().campaignRules.difficulty.enemyHealthMultiplier:
                rules.tags.getFloat(base,1f);
            rules.tags.remove(base);
            restoreSpawner();
        }
        if(sync && net.server())Call.setRules(rules);
    }

    /** Use the native placement, effects and payload logic for each spawn point.
     * Distribute 3N enemies over the engine's M callbacks, including rounded boss waves. */
    private static final class LegendarySpawner extends WaveSpawner{
        private SpawnGroup current;
        private int target,count,remainder;
        private boolean wave;

        @Override public void reset(){
            if(spawner==this)super.reset();
            else getSpawns().clear();
        }

        @Override public void spawnEnemies(){
            wave=true;
            try{super.spawnEnemies();}
            finally{wave=false;current=null;}
        }

        @Override public void spawnUnit(SpawnGroup group,float x,float y){
            if(!wave || group.team!=null && group.team!=state.rules.waveTeam){
                super.spawnUnit(group,x,y);
                return;
            }
            if(current!=group){
                current=group;
                int n=group.getSpawned(state.wave-1);
                target=n*3;
                float scaled=state.isCampaign()?n*state.getPlanet().campaignRules.difficulty.enemySpawnMultiplier:n;
                count=Math.max(1,group.effect==StatusEffects.boss?(int)scaled:Mathf.round(scaled));
                remainder=0;
            }
            remainder+=target;
            while(remainder>=count){
                remainder-=count;
                super.spawnUnit(group,x,y);
            }
        }
    }
}
