package gtnhqol.justenoughcalculation.forge;

import java.nio.file.Path;

import com.google.gson.JsonElement;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.mc.Platform;
import gtnhqol.justenoughcalculation.utils.ClientUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import com.mojang.blaze3d.platform.Window;
import net.minecraftforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

/** The Forge 1.20.1 entry point. Client-only: on a dedicated server it does nothing. */
@Mod(JustEnoughCalculation.MODID)
public final class ForgeEntry {

    public ForgeEntry() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        Client.init(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Kept in its own class so a server never loads the client classes it names. */
    private static final class Client {
        static void init(IEventBus modBus) {
            Platform.instance = new ForgePlatform();
            JustEnoughCalculation.init();
            JustEnoughCalculation.createKeys(JustEnoughCalculation.MODID + ".key.category");
            modBus.addListener((RegisterKeyMappingsEvent e) -> {
                e.register(JecaGui.keyOpenGuiCraft);
                e.register(JecaGui.keyOpenGuiMath);
            });

            IEventBus bus = MinecraftForge.EVENT_BUS;
            bus.addListener((TickEvent.ClientTickEvent e) -> {
                if (e.phase == TickEvent.Phase.END) JustEnoughCalculation.onClientTick();
            });
            bus.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> JustEnoughCalculation.onJoin());
            bus.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
                if (e.getPlayer() != null) JustEnoughCalculation.onLeave();
            });
            bus.addListener((RegisterClientCommandsEvent e) -> e.getDispatcher().register(JustEnoughCalculation.command()));

            // ahead of the recipe viewer, as NEI's input handlers ran ahead of its panels. Beside NEI Rewrite only a pick-up
            // from its lists goes ahead of it: the other clicks and the wheel come after it, for its menus and windows
            boolean nei = ModList.get().isLoaded("notenoughitems");
            EventPriority mouse = nei ? EventPriority.LOWEST : EventPriority.HIGHEST;
            // the raw click comes before any screen event: NEI listens to those at the highest priority too, and which of two
            // mods registers first is left to chance here
            bus.addListener(EventPriority.HIGHEST, (InputEvent.MouseButton.Pre e) -> {
                Minecraft mc = Minecraft.getInstance();
                if (e.getAction() != GLFW.GLFW_PRESS || mc.getOverlay() != null || !(mc.screen instanceof JecaGui)) return;
                Window window = mc.getWindow();
                double x = mc.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
                double y = mc.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
                int button = ClientUtils.button(e.getButton());
                if (nei ? JecaGui.screenPickUp(x, y, button) : JecaGui.screenPressed(x, y, button)) e.setCanceled(true);
            });
            if (nei) bus.addListener(EventPriority.LOWEST, (ScreenEvent.MouseButtonPressed.Pre e) -> {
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
                        && JecaGui.screenWheel(e.getMouseX(), e.getMouseY(), e.getScrollDelta()))
                    e.setCanceled(true);
            });
            bus.addListener(EventPriority.HIGHEST, (ScreenEvent.KeyPressed.Pre e) -> {
                if (e.getScreen() instanceof JecaGui && JecaGui.keyPressedByWidgets(e.getKeyCode())) e.setCanceled(true);
            });
        }
    }

    private static final class ForgePlatform extends Platform {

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
            return ingredient instanceof net.minecraftforge.fluids.FluidStack f ? Mc.fluidData(f.getTag()) : null;
        }

        @Override
        public String fluidName(Fluid fluid) {
            return fluid.getFluidType().getDescription().getString();
        }

        @Override
        public FluidSprite fluidSprite(Fluid fluid) {
            IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
            ResourceLocation texture = extensions.getFlowingTexture();
            if (texture == null) texture = extensions.getStillTexture();
            TextureAtlasSprite sprite = texture == null ? null
                    : Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
            return new FluidSprite(sprite, extensions.getTintColor());
        }
    }
}
