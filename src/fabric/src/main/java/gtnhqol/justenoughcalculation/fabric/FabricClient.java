package gtnhqol.justenoughcalculation.fabric;

import java.nio.file.Path;

import com.google.gson.JsonElement;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.mc.Platform;
import gtnhqol.justenoughcalculation.utils.ClientUtils;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.level.material.Fluid;
//#if >=26.1.2
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
//#else
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
//#endif

/** The Fabric entry point (fabric.mod.json, "client"). */
public final class FabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        Platform.instance = new FabricPlatform();
        JustEnoughCalculation.init();

        //#if >=26.1.2
        JustEnoughCalculation.createKeys(KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(JustEnoughCalculation.MODID, "main")));
        KeyMappingHelper.registerKeyMapping(JecaGui.keyOpenGuiCraft);
        KeyMappingHelper.registerKeyMapping(JecaGui.keyOpenGuiMath);
        //#else
        JustEnoughCalculation.createKeys(JustEnoughCalculation.MODID + ".key.category");
        KeyBindingHelper.registerKeyBinding(JecaGui.keyOpenGuiCraft);
        KeyBindingHelper.registerKeyBinding(JecaGui.keyOpenGuiMath);
        //#endif

        ClientTickEvents.END_CLIENT_TICK.register(mc -> JustEnoughCalculation.onClientTick());
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> mc.execute(JustEnoughCalculation::onJoin));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(JustEnoughCalculation::onLeave));
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) -> dispatcher.register(JustEnoughCalculation.command()));
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
            if (screen instanceof JecaGui) listen(screen);
        });
    }

    /** The calculator's input, in a phase ahead of the recipe viewer's: GTNH's handlers ran ahead of NEI's panels. */
    private static void listen(Screen screen) {
        //#if >=26.1.2
        Identifier first = Identifier.fromNamespaceAndPath(JustEnoughCalculation.MODID, "input");
        //#elif >=1.21.1
        ResourceLocation first = ResourceLocation.fromNamespaceAndPath(JustEnoughCalculation.MODID, "input");
        //#else
        ResourceLocation first = new ResourceLocation(JustEnoughCalculation.MODID, "input");
        //#endif

        // beside NEI Rewrite only a pick-up from its lists goes ahead of it: the other clicks and the wheel come after it, so
        // that its menus and windows over the calculator get theirs
        boolean besideNei = FabricLoader.getInstance().isModLoaded("notenoughitems");
        //#if >=26.1.2
        Identifier after = Identifier.fromNamespaceAndPath(JustEnoughCalculation.MODID, "input_after");
        //#elif >=1.21.1
        ResourceLocation after = ResourceLocation.fromNamespaceAndPath(JustEnoughCalculation.MODID, "input_after");
        //#else
        ResourceLocation after = new ResourceLocation(JustEnoughCalculation.MODID, "input_after");
        //#endif
        ScreenMouseEvents.allowMouseClick(screen).addPhaseOrdering(Event.DEFAULT_PHASE, after);
        ScreenMouseEvents.allowMouseScroll(screen).addPhaseOrdering(Event.DEFAULT_PHASE, after);
        //#if >=26.1.2
        Identifier mouse = besideNei ? after : first;
        //#else
        ResourceLocation mouse = besideNei ? after : first;
        //#endif
        ScreenMouseEvents.allowMouseClick(screen).addPhaseOrdering(first, Event.DEFAULT_PHASE);
        ScreenMouseEvents.allowMouseRelease(screen).addPhaseOrdering(first, Event.DEFAULT_PHASE);
        ScreenMouseEvents.allowMouseScroll(screen).addPhaseOrdering(first, Event.DEFAULT_PHASE);
        ScreenKeyboardEvents.allowKeyPress(screen).addPhaseOrdering(first, Event.DEFAULT_PHASE);
        // NEI Rewrite has an early phase of its own on these versions, so this one has to be ahead of that too
        //#if 1.21.1
        ResourceLocation nei = ResourceLocation.fromNamespaceAndPath("notenoughitems", "early");
        //#elif 1.20.1
        ResourceLocation nei = new ResourceLocation("notenoughitems", "early");
        //#endif
        //#if <=1.21.1
        ScreenMouseEvents.allowMouseClick(screen).addPhaseOrdering(first, nei);
        ScreenMouseEvents.allowMouseRelease(screen).addPhaseOrdering(first, nei);
        ScreenMouseEvents.allowMouseScroll(screen).addPhaseOrdering(first, nei);
        ScreenKeyboardEvents.allowKeyPress(screen).addPhaseOrdering(first, nei);
        //#endif

        //#if >=26.1.2
        if (besideNei) ScreenMouseEvents.allowMouseClick(screen).register(first, (s, event) ->
                !JecaGui.screenPickUp(event.x(), event.y(), ClientUtils.button(event.button())));
        ScreenMouseEvents.allowMouseClick(screen).register(mouse, (s, event) ->
                !JecaGui.screenPressed(event.x(), event.y(), ClientUtils.button(event.button())));
        ScreenMouseEvents.allowMouseRelease(screen).register(first, (s, event) -> {
            JecaGui.screenReleased(event.x(), event.y(), ClientUtils.button(event.button()));
            return true;
        });
        ScreenKeyboardEvents.allowKeyPress(screen).register(first, (s, event) ->
                !JecaGui.keyPressedByWidgets(event.key()));
        //#else
        if (besideNei) ScreenMouseEvents.allowMouseClick(screen).register(first, (s, x, y, button) ->
                !JecaGui.screenPickUp(x, y, ClientUtils.button(button)));
        ScreenMouseEvents.allowMouseClick(screen).register(mouse, (s, x, y, button) ->
                !JecaGui.screenPressed(x, y, ClientUtils.button(button)));
        ScreenMouseEvents.allowMouseRelease(screen).register(first, (s, x, y, button) -> {
            JecaGui.screenReleased(x, y, ClientUtils.button(button));
            return true;
        });
        ScreenKeyboardEvents.allowKeyPress(screen).register(first, (s, key, scancode, modifiers) ->
                !JecaGui.keyPressedByWidgets(key));
        //#endif
        ScreenMouseEvents.allowMouseScroll(screen).register(mouse, (s, x, y, horizontal, vertical) ->
                !JecaGui.screenWheel(x, y, vertical));
    }

    private static final class FabricPlatform extends Platform {

        @Override
        public Path configDir() {
            return FabricLoader.getInstance().getConfigDir();
        }

        @Override
        public boolean isLoaded(String modId) {
            return FabricLoader.getInstance().isModLoaded(modId);
        }

        @Override
        public String modName(String modId) {
            return FabricLoader.getInstance().getModContainer(modId)
                    .map(c -> c.getMetadata().getName())
                    .orElse(modId);
        }

        @Override
        public JsonElement fluidData(Object ingredient) {
            if (!(ingredient instanceof mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient f)) return null;
            //#if 1.20.1
            return Mc.fluidData(f.getTag().orElse(null));
            //#elif 1.21.1
            return Mc.fluidData(f.getFluidVariant().getComponents());
            //#else
            return Mc.fluidData(f.getFluidVariant().getComponentsPatch());
            //#endif
        }

        @Override
        public String fluidName(Fluid fluid) {
            return FluidVariantAttributes.getName(FluidVariant.of(fluid)).getString();
        }

        //#if <=1.21.1
        @Override
        public FluidSprite fluidSprite(Fluid fluid) {
            FluidVariant variant = FluidVariant.of(fluid);
            TextureAtlasSprite[] sprites = FluidVariantRendering.getSprites(variant);
            // still, then flowing
            TextureAtlasSprite sprite = sprites == null ? null
                    : sprites.length > 1 && sprites[1] != null ? sprites[1] : sprites[0];
            return new FluidSprite(sprite, FluidVariantRendering.getColor(variant));
        }
        //#endif
    }
}
