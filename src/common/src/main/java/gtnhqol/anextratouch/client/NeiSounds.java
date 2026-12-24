package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.Settings;
import gtnhqol.anextratouch.logic.ScrollPitch;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.sounds.SoundSource;

/**
 * Sounds for NEI Rewrite's bookmarks, scrolling, giving, copying and deleting, and the heart on a new bookmark. NEI is
 * optional and reached by reflection, so the mod builds without its jar; an NEI without these calls (before 1.5.0) is
 * left alone.
 */
final class NeiSounds {

    private static final ScrollPitch SCROLL = new ScrollPitch();

    private static boolean looked;
    private static Method groups;
    private static Method itemsLoaded;
    // how many bookmarks there were last time, or -1 before the first count in this world
    private static int bookmarks = -1;

    private NeiSounds() {
    }

    /** A new world has its own starting count: loading it is not the player adding anything. */
    static void clear() {
        bookmarks = -1;
    }

    /** Every tick in a world. The first one hooks NEI, when bookmarks can be read safely. */
    static void tick() {
        if (!looked) {
            looked = true;
            hook();
        }
        if (groups != null && bookmarks < 0 && ready()) bookmarks = count();
    }

    /** NEI leaves out bookmarks of items it hasn't listed yet, so a count before its list is built is too low. */
    private static boolean ready() {
        try {
            return (Boolean) itemsLoaded.invoke(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            AnExtraTouch.LOGGER.warn("Couldn't ask NEI about its item list", e);
            groups = null;
            return false;
        }
    }

    private static void hook() {
        Class<?> api;
        try {
            api = Class.forName("codechicken.nei.api.API", false, NeiSounds.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return;
        }
        try {
            itemsLoaded = api.getMethod("isItemListLoaded");
            groups = api.getMethod("getBookmarkGroups");
            api.getMethod("onBookmarksChanged", Runnable.class).invoke(null, (Runnable) NeiSounds::bookmarksChanged);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            groups = null;
            AnExtraTouch.LOGGER.info("This NEI can't report bookmark changes, so they make no sound");
        }
        try {
            api.getMethod("onPanelAction", Consumer.class).invoke(null, (Consumer<Object>) NeiSounds::panelAction);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            AnExtraTouch.LOGGER.info("This NEI can't report scrolling and deleting, so they make no sound");
        }
        try {
            api.getMethod("onItemAction", Consumer.class).invoke(null, (Consumer<Object>) NeiSounds::itemAction);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            AnExtraTouch.LOGGER.info("This NEI can't report giving and copying items, so they make no sound");
        }
        try {
            hookHeart(api);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            AnExtraTouch.LOGGER.info("This NEI can't draw over new bookmarks, so they get no heart");
        }
    }

    /** NEI's BookmarkEffect, implemented without compiling against it. NEI's animation option turns the heart off. */
    private static void hookHeart(Class<?> api) throws ReflectiveOperationException {
        ClassLoader loader = NeiSounds.class.getClassLoader();
        Class<?> effect = Class.forName("codechicken.nei.api.BookmarkEffect", false, loader);
        Field animation = Class.forName("codechicken.nei.NEIConfig", false, loader).getField("BOOKMARKS_ANIMATION");
        Method animated = animation.getType().getMethod("get");
        Object heart = Proxy.newProxyInstance(loader, new Class<?>[] { effect }, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> "An Extra Touch's bookmark heart";
                };
            }
            if (Boolean.TRUE.equals(animated.invoke(animation.get(null)))) {
                // draw(graphics, stack, x, y, size, age)
                //#if <=1.21.1
                GuiGraphics graphics = (GuiGraphics) args[0];
                //#else
                GuiGraphicsExtractor graphics = (GuiGraphicsExtractor) args[0];
                //#endif
                NeiHeart.draw(graphics, (Integer) args[2], (Integer) args[3], (Integer) args[4], (Long) args[5]);
            }
            return null;
        });
        api.getMethod("addBookmarkEffect", effect).invoke(null, heart);
    }

    /** {@code action} is NEI's ItemAction record. Favorites make no sound, as in the original. */
    private static void itemAction(Object action) {
        if (!AnExtraTouch.settings().extraCreativeActions) return;
        String type;
        try {
            type = String.valueOf(action.getClass().getMethod("type").invoke(action));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return;
        }
        if (type.equals("GIVE")) {
            play("item.pickup", 1);
        } else if (type.equals("COPY")) {
            play("item.clone", 1);
        }
    }

    private static int count() {
        try {
            int n = 0;
            for (Object group : (List<?>) groups.invoke(null)) {
                n += ((List<?>) group.getClass().getMethod("items").invoke(group)).size();
            }
            return n;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            AnExtraTouch.LOGGER.warn("Couldn't read NEI's bookmarks", e);
            groups = null;
            return -1;
        }
    }

    private static void bookmarksChanged() {
        if (Minecraft.getInstance().level == null || groups == null) return;
        int before = bookmarks;
        // while NEI is listing its items the count can't be trusted: start over once it has finished
        bookmarks = ready() ? count() : -1;
        if (groups == null) return;
        if (before < 0 || bookmarks < 0 || bookmarks == before) return;
        if (AnExtraTouch.settings().extraBookmarks) play(bookmarks > before ? "bookmark.add" : "bookmark.remove", 1);
    }

    /** {@code action} is NEI's PanelAction enum. */
    private static void panelAction(Object action) {
        Settings s = AnExtraTouch.settings();
        String name = String.valueOf(action);
        if (name.equals("SCROLL")) {
            float pitch = SCROLL.at(System.nanoTime() / 1_000_000);
            if (pitch > 0 && s.extraScreenScroll) play("generic.scroll", pitch);
        } else if (name.equals("DELETE") && s.extraCreativeActions) {
            play("item.delete_partial", 1);
        }
    }

    private static void play(String event, float pitch) {
        float volume = (float) AnExtraTouch.settings().extraSoundsVolume;
        if (volume <= 0) return;
        Sounds.play(Sounds.flat(Sounds.event(event), SoundSource.PLAYERS, volume, pitch));
    }
}
