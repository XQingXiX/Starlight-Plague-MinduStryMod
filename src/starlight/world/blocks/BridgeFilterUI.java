package starlight.world.blocks;

import arc.Core;
import arc.func.Prov;
import arc.scene.ui.layout.Table;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.ctype.UnlockableContent;
import mindustry.gen.Building;
import mindustry.gen.Icon;
import mindustry.type.Item;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.world.blocks.ItemSelection;

final class BridgeFilterUI{
    private BridgeFilterUI(){}

    // Item bridges use the same bottom-centred configuration anchor as unloaders.
    static void itemButton(Building bridge, Table table, Prov<Item> current){
        table.button(Icon.filter, 26f, () -> {
            table.clearChildren();
            Runnable collapse = () -> {
                table.clearChildren();
                itemButton(bridge,table,current);
                table.pack();
            };
            table.table(header -> {
                header.button(Icon.upOpen, 22f, collapse).size(40f);
                header.button("@starlight.filter.clear", Icon.cancel, 18f, () -> {
                    if(bridge.isValid()) bridge.configure(null);
                    collapse.run();
                }).disabled(b -> current.get() == null).height(40f).growX();
            }).growX().row();
            ItemSelection.buildTable(bridge.block,table,Vars.content.items(),current,value -> {
                if(bridge.isValid()) bridge.configure(value);
                collapse.run();
            },false,bridge.block.selectionRows,bridge.block.selectionColumns);
            table.pack();
        }).size(42f).tooltip(Core.bundle.get("starlight.filter.items"));
    }

    // Keep both axes free for tapping bridge endpoints, even at low zoom.
    static void align(Building bridge, Table table){
        float offset = bridge.block.size * Vars.tilesize / 2f + 1f;
        var point = Core.input.mouseScreen(bridge.x + offset, bridge.y + offset);
        float x = point.x - Core.scene.marginLeft, y = point.y - Core.scene.marginBottom;
        var opposite = Core.input.mouseScreen(bridge.x - offset, bridge.y - offset);
        if(x + table.getWidth() > Core.scene.getWidth() - Core.scene.marginRight - Core.scene.marginLeft){
            x = opposite.x - Core.scene.marginLeft - table.getWidth();
        }
        if(y + table.getHeight() > Core.scene.getHeight() - Core.scene.marginTop - Core.scene.marginBottom){
            y = opposite.y - Core.scene.marginBottom - table.getHeight();
        }
        table.setPosition(x,y);
    }

    static <T extends UnlockableContent> void build(Building bridge, Table table, Seq<T> choices, Prov<T> current){
        String title = Core.bundle.get(bridge.block.hasLiquids ? "starlight.filter.liquids" : "starlight.filter.items");
        table.button(Icon.filter, 26f, () -> {
            var dialog = new BaseDialog(title);
            ItemSelection.buildTable(bridge.block, dialog.cont, choices, current, value -> {
                if(bridge.isValid()) bridge.configure(value);
                dialog.hide();
            }, false, 6, 5);
            dialog.cont.row();
            dialog.cont.button("@starlight.filter.clear", Icon.cancel, () -> {
                if(bridge.isValid()) bridge.configure(null);
                dialog.hide();
            }).disabled(b -> current.get() == null).growX().height(46f).padTop(8f);
            dialog.addCloseButton();
            dialog.show();
        }).size(42f).tooltip(title);
    }
}
