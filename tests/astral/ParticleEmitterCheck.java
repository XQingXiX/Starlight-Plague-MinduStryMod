package test;

import arc.*;
import arc.math.geom.Point2;
import arc.mock.*;
import arc.util.*;
import arc.util.io.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.world.Block;
import static mindustry.Vars.*;

/** Headless flow and configuration tests against the built mod. */
public class ParticleEmitterCheck{
    static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    static Building place(int x,int y,Block block){
        world.tile(x,y).setBlock(block,Team.sharded);
        return world.build(x,y);
    }
    static void tap(Building a,Building b){a.configured(null,b.pos());}
    static int links(Building a){return ((Point2[])a.config()).length;}

    public static void main(String[] args)throws Exception{
        headless=true;
        loadLocales=false;
        Core.app=new MockApplication();
        Core.audio=new MockAudio();
        Core.files=new MockFiles();
        Core.settings=new Settings();
        var root=Files.createTempDirectory("starlight-emitter-");
        var dir=new arc.files.Fi(root.toFile());
        Runtime.getRuntime().addShutdownHook(new Thread(dir::deleteDirectory));
        Files.copy(Path.of(args[0]),Files.createDirectory(root.resolve("mods")).resolve("starlight.jar"));
        Core.settings.setDataDirectory(dir);
        Core.bundle=I18NBundle.createEmptyBundle();
        net=new mindustry.net.Net(null);
        Vars.init();
        content.createBaseContent();
        content.createModContent();
        content.init();
        check(!mods.hasContentErrors(),"content");
        world.loadGenerator(120,120,t->{t.fill();for(var tile:t)tile.setFloor(Blocks.stone.asFloor());});
        Time.delta=1;
        var water=Liquids.water;
        var lumen=content.liquid("starlight-lumina");
        var type=content.block("starlight-particle-field-emitter");
        var refinery=content.block("starlight-star-refinery");
        var a=place(15,40,type);
        var b=place(45,40,type);
        var c=place(75,40,type);
        var f=place(92,40,refinery);
        var g=place(75,52,content.block("starlight-star-smelter"));
        var source=place(14,40,Blocks.conduit);
        source.rotation=0;
        source.updateProximity();
        a.updateProximity();
        source.liquids.add(water,6);
        for(int i=0;i<6;i++){Time.time++;source.updateTile();}
        check(a.liquids.get(water)>0,"conduit feed");
        a.liquids.clear();
        tap(a,c);
        tap(a,source);
        tap(a,a);
        tap(a,place(17,52,Blocks.liquidTank));
        var enemy=place(22,40,refinery);
        enemy.changeTeam(Team.crux);
        tap(a,enemy);
        check(links(a)==0,"range, self, storage and team");
        tap(a,b);tap(b,c);tap(c,f);tap(c,g);
        check(links(a)==1 && links(b)==2 && links(c)==3,"bidirectional configuration");
        f.liquids.add(lumen,4);
        a.handleLiquid(source,water,65);
        check(!a.acceptLiquid(source,lumen),"input mismatch");
        for(int i=0;i<240;i++){
            a.updateTile();b.updateTile();c.updateTile();
        }
        check(f.liquids.get(water)==refinery.liquidCapacity && f.liquids.get(lumen)==4,"separate input/output slots");
        check(g.liquids.get(water)==0,"recipe mismatch");
        check(Math.abs(a.liquids.get(water)+b.liquids.get(water)+c.liquids.get(water)+f.liquids.get(water)-65)<.001,"mass conservation");
        tap(b,a);
        check(links(a)==0 && links(b)==1,"unlink from other end");
        b.liquids.clear();
        b.handleLiquid(source,lumen,40);
        float before=c.liquids.get(water);
        c.updateTile();b.updateTile();
        check(c.liquids.get(lumen)==0 && b.liquids.get(water)==0 && c.liquids.get(water)==before,"relay mismatch");
        c.liquids.clear();
        for(int i=0;i<50;i++){b.updateTile();c.updateTile();}
        check(g.liquids.get(lumen)==g.block.liquidCapacity && f.liquids.get(lumen)==4,"second product");
        var d=place(60,55,type);
        tap(d,c);tap(d,b);
        tap(c,f);tap(c,g);
        for(int i=0;i<300;i++){b.updateTile();c.updateTile();d.updateTile();}
        check(Math.abs(b.liquids.get(lumen)+c.liquids.get(lumen)+d.liquids.get(lumen)-16)<.001,"cycle");
        var stream=new ByteArrayOutputStream();
        b.writeAll(new Writes(new DataOutputStream(stream)));
        var config=b.config();
        b.configured(null,new Point2[0]);
        check(links(c)==1 && links(d)==1 && links(b)==0,"clear");
        b.configured(null,config);
        check(links(b)==2 && links(c)==2 && links(d)==2,"schematic");
        b.readAll(new Reads(new DataInputStream(new ByteArrayInputStream(stream.toByteArray()))),b.version());
        check(links(b)==2 && b.liquids.get(lumen)>0,"save/load");
        d.tile.setAir();
        check(links(b)==1 && links(c)==1,"destroyed relay");
        c.changeTeam(Team.crux);
        b.updateTile();c.updateTile();
        check(links(c)==0 && links(b)==0,"team change");
        var split=place(15,80,type);
        Building[] sinks=new Building[9];
        for(int i=0;i<sinks.length;i++){
            sinks[i]=place(20+3*i,80,refinery);
            tap(split,sinks[i]);
        }
        check(links(split)==8,"limit");
        split.liquids.add(water,4);
        split.updateTile();
        for(int i=0;i<8;i++)check(sinks[i].liquids.get(water)==.5f,"fair distribution "+i);
        check(sinks[8].liquids.get(water)==0,"ninth link");
        split.liquids.add(water,80);
        split.updateTile();
        check(sinks[0].liquids.get(water)==2.5f,"flow limit");
        sinks[0].tile.setAir();
        split.updateTile();
        check(links(split)==7,"destroyed factory");
        System.out.println("PASS PARTICLE FIELD");
    }
}
