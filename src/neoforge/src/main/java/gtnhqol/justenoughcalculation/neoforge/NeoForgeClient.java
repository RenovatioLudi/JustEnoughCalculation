package gtnhqol.justenoughcalculation.neoforge;

import java.nio.file.Path;

import com.google.gson.JsonElement;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.mc.Platform;
import gtnhqol.justenoughcalculation.utils.ClientUtils;
import net.minecraft.world.level.material.Fluid;
//#if >=26.1.2
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
//#endif
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The NeoForge entry point: a client-only mod (it does nothing on a dedicated server). */
@Mod(value = JustEnoughCalculation.MODID, dist = Dist.CLIENT)
public final class NeoForgeClient {

    public NeoForgeClient(IEventBus modBus) {
        Platform.instance = new NeoForgePlatform();
        JustEnoughCalculation.init();

        //#if >=26.1.2
        KeyMapping.Category category =
                new KeyMapping.Category(Identifier.fromNamespaceAndPath(JustEnoughCalculation.MODID, "main"));
        JustEnoughCalculation.createKeys(category);
        //#else
        JustEnoughCalculation.createKeys(JustEnoughCalculation.MODID + ".key.category");
        //#endif
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            //#if >=26.1.2
            e.registerCategory(category);
            //#endif
            e.register(JecaGui.keyOpenGuiCraft);
            e.register(JecaGui.keyOpenGuiMath);
        });

        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post e) -> JustEnoughCalculation.onClientTick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> JustEnoughCalculation.onJoin());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            if (e.getPlayer() != null) JustEnoughCalculation.onLeave();
        });
        bus.addListener((RegisterClientCommandsEvent e) -> e.getDispatcher().register(JustEnoughCalculation.command()));

        // ahead of the recipe viewer, as NEI's input handlers ran ahead of its panels
        // beside NEI Rewrite only a pick-up from its lists goes ahead of it: the other clicks and the wheel come after it
        boolean nei = ModList.get().isLoaded("notenoughitems");
        EventPriority mouse = nei ? EventPriority.LOWEST : EventPriority.HIGHEST;
        if (nei) bus.addListener(EventPriority.HIGHEST, (ScreenEvent.MouseButtonPressed.Pre e) -> {
            if (e.getScreen() instanceof JecaGui
                    && JecaGui.screenPickUp(e.getMouseX(), e.getMouseY(), ClientUtils.button(e.getButton())))
                e.setCanceled(true);
        });
        bus.addListener(mouse, (ScreenEvent.MouseButtonPressed.Pre e) -> {
            if (e.getScreen() instanceof JecaGui
                    && JecaGui.screenPressed(e.getMouseX(), e.getMouseY(), ClientUtils.button(e.getButton())))
                e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, (ScreenEvent.MouseButtonReleased.Pre e) -> {
            if (e.getScreen() instanceof JecaGui)
                JecaGui.screenReleased(e.getMouseX(), e.getMouseY(), ClientUtils.button(e.getButton()));
        });
        bus.addListener(mouse, (ScreenEvent.MouseScrolled.Pre e) -> {
            if (e.getScreen() instanceof JecaGui
                    && JecaGui.screenWheel(e.getMouseX(), e.getMouseY(), e.getScrollDeltaY()))
                e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGHEST, (ScreenEvent.KeyPressed.Pre e) -> {
            //#if >=26.1.2
            int key = e.getKeyEvent().key();
            //#else
            int key = e.getKeyCode();
            //#endif
            if (e.getScreen() instanceof JecaGui && JecaGui.keyPressedByWidgets(key)) e.setCanceled(true);
        });
    }

    private static final class NeoForgePlatform extends Platform {

        @Override
        public Path configDir() {
            return FMLPaths.CONFIGDIR.get();
        }

        @Override
        public boolean isLoaded(String modId) {
            return ModList.get().isLoaded(modId);
        }

        @Override
        public String modName(String modId) {
            return ModList.get().getModContainerById(modId)
                    .map(c -> c.getModInfo().getDisplayName())
                    .orElse(modId);
        }

        @Override
        public JsonElement fluidData(Object ingredient) {
            return ingredient instanceof net.neoforged.neoforge.fluids.FluidStack f
                    ? Mc.fluidData(f.getComponentsPatch()) : null;
        }

        @Override
        public String fluidName(Fluid fluid) {
            //#if >=26.4
        return fluid.getDescription().getString();
        //#else
        return fluid.getFluidType().getDescription().getString();
        //#endif
        }

        //#if <=1.21.1
        @Override
        public FluidSprite fluidSprite(Fluid fluid) {
            IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
            ResourceLocation texture = extensions.getFlowingTexture();
            if (texture == null) texture = extensions.getStillTexture();
            TextureAtlasSprite sprite = texture == null ? null
                    : Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
            return new FluidSprite(sprite, extensions.getTintColor());
        }
        //#endif
    }
}
