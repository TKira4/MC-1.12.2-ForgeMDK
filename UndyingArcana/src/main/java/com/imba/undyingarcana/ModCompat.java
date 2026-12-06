package com.imba.undyingarcana;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.AbstractCollection;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.enchantment.Enchantment;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.ASMEventHandler;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventBus;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.IEventListener;
import net.minecraftforge.fml.common.eventhandler.ListenerList;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Runtime compatibility fixes for third-party mods in the Zombie Angry modpack:
 * - Wonderful Enchantments 0.6.0: PhoenixDiveEnchantment.onUpdate(WorldTickEvent) mutates a HashMap while iterating
 *   its entrySet(), crashing dedicated servers with ConcurrentModificationException when multiple dive waves tick.
 */
public final class ModCompat {
    private static final Logger LOG = LogManager.getLogger("UndyingArcana-Compat");
    private static final String PHOENIX_CLASS = "com.wonderfulenchantments.enchantments.PhoenixDiveEnchantment";

    private ModCompat() {
    }

    public static void postInit() {
        if (Loader.isModLoaded("wonderful_enchantments")) {
            patchPhoenixDive();
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void patchPhoenixDive() {
        try {
            Class<?> cls = Class.forName(PHOENIX_CLASS);
            List<Object> targets = new ArrayList<>();
            targets.add(null); // static fields
            for (Enchantment ench : ForgeRegistries.ENCHANTMENTS.getValuesCollection()) {
                if (cls.isInstance(ench) && !targets.contains(ench)) {
                    targets.add(ench);
                }
            }

            int busId = getBusId(MinecraftForge.EVENT_BUS);
            ListenerList list = new TickEvent.WorldTickEvent(Side.SERVER, TickEvent.Phase.END, null).getListenerList();
            IEventListener[] listeners = list.getListeners(busId);
            int wrapped = 0;
            for (IEventListener l : listeners) {
                String desc = String.valueOf(l);
                if (desc.contains("PhoenixDiveEnchantment") && !desc.startsWith("UA-SafeWrap[")) {
                    Object owner = extractOwner(l);
                    if (cls.isInstance(owner) && !targets.contains(owner)) {
                        targets.add(owner);
                    }
                    EventPriority prio = l instanceof ASMEventHandler ? ((ASMEventHandler) l).getPriority() : EventPriority.NORMAL;
                    list.unregister(busId, l);
                    list.register(busId, prio, new SafePhoenixListener(l, cls, targets));
                    wrapped++;
                }
            }

            int replaced = 0;
            for (Class<?> c = cls; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (Modifier.isFinal(f.getModifiers()) || !f.getType().isAssignableFrom(SafeHashMap.class)) {
                        continue;
                    }
                    f.setAccessible(true);
                    if (Modifier.isStatic(f.getModifiers())) {
                        Object v = f.get(null);
                        if (v instanceof Map && !(v instanceof SafeHashMap)) {
                            f.set(null, new SafeHashMap((Map) v));
                            replaced++;
                        }
                    } else {
                        for (Object t : targets) {
                            if (t != null && c.isInstance(t)) {
                                Object v = f.get(t);
                                if (v instanceof Map && !(v instanceof SafeHashMap)) {
                                    f.set(t, new SafeHashMap((Map) v));
                                    replaced++;
                                }
                            }
                        }
                    }
                }
            }
            LOG.info("Patched Wonderful Enchantments PhoenixDiveEnchantment (wrapped {} tick listener(s), upgraded {} map(s)).",
                    wrapped, replaced);
        } catch (Throwable t) {
            LOG.warn("Could not apply PhoenixDiveEnchantment crash guard", t);
        }
    }

    private static int getBusId(EventBus bus) {
        try {
            Field f = EventBus.class.getDeclaredField("busID");
            f.setAccessible(true);
            return f.getInt(bus);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static Object extractOwner(IEventListener l) {
        if (!(l instanceof ASMEventHandler)) {
            return null;
        }
        try {
            Field f = ASMEventHandler.class.getDeclaredField("owner");
            f.setAccessible(true);
            Object owner = f.get(l);
            if (owner != null) {
                return owner;
            }
        } catch (Throwable ignored) {
        }
        try {
            Field f = ASMEventHandler.class.getDeclaredField("handler");
            f.setAccessible(true);
            Object handler = f.get(l);
            if (handler != null) {
                for (Field hf : handler.getClass().getDeclaredFields()) {
                    hf.setAccessible(true);
                    return hf.get(handler);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static final class SafePhoenixListener implements IEventListener {
        private final IEventListener delegate;
        private final Class<?> phoenixClass;
        private final List<Object> targets;
        private boolean logged;

        SafePhoenixListener(IEventListener delegate, Class<?> phoenixClass, List<Object> targets) {
            this.delegate = delegate;
            this.phoenixClass = phoenixClass;
            this.targets = targets;
        }

        @Override
        public void invoke(Event event) {
            try {
                delegate.invoke(event);
            } catch (ConcurrentModificationException ex) {
                clearStuckMaps();
                if (!logged) {
                    logged = true;
                    LOG.warn("Intercepted ConcurrentModificationException in PhoenixDiveEnchantment.onUpdate; server crash prevented.", ex);
                }
            }
        }

        private void clearStuckMaps() {
            for (Class<?> c = phoenixClass; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (!Map.class.isAssignableFrom(f.getType())) {
                        continue;
                    }
                    try {
                        f.setAccessible(true);
                        if (Modifier.isStatic(f.getModifiers())) {
                            Object m = f.get(null);
                            if (m instanceof Map) {
                                ((Map<?, ?>) m).clear();
                            }
                        } else {
                            for (Object t : targets) {
                                if (t != null && c.isInstance(t)) {
                                    Object m = f.get(t);
                                    if (m instanceof Map) {
                                        ((Map<?, ?>) m).clear();
                                    }
                                }
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
        }

        @Override
        public String toString() {
            return "UA-SafeWrap[" + delegate + "]";
        }
    }

    /**
     * Drop-in HashMap subclass whose entrySet/keySet/values iterators snapshot entries under lock and forward remove()
     * safely, eliminating ConcurrentModificationException when a mod mutates the map inside a for-each loop.
     */
    private static final class SafeHashMap<K, V> extends HashMap<K, V> {
        private static final long serialVersionUID = 1L;

        SafeHashMap(Map<? extends K, ? extends V> m) {
            super(m);
        }

        @Override
        public synchronized V get(Object key) {
            return super.get(key);
        }

        @Override
        public synchronized boolean containsKey(Object key) {
            return super.containsKey(key);
        }

        @Override
        public synchronized V put(K key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized void putAll(Map<? extends K, ? extends V> m) {
            super.putAll(m);
        }

        @Override
        public synchronized V remove(Object key) {
            return super.remove(key);
        }

        @Override
        public synchronized boolean remove(Object key, Object value) {
            return super.remove(key, value);
        }

        @Override
        public synchronized void clear() {
            super.clear();
        }

        @Override
        public synchronized int size() {
            return super.size();
        }

        @Override
        public synchronized boolean isEmpty() {
            return super.isEmpty();
        }

        private synchronized List<Map.Entry<K, V>> snapshot() {
            List<Map.Entry<K, V>> copy = new ArrayList<>(super.size());
            for (Map.Entry<K, V> e : super.entrySet()) {
                copy.add(new EntryView(e.getKey(), e.getValue()));
            }
            return copy;
        }

        private final class EntryView implements Map.Entry<K, V> {
            private final K key;
            private V val;

            EntryView(K key, V val) {
                this.key = key;
                this.val = val;
            }

            @Override
            public K getKey() {
                return key;
            }

            @Override
            public V getValue() {
                return val;
            }

            @Override
            public V setValue(V value) {
                V old = val;
                val = value;
                SafeHashMap.this.put(key, value);
                return old;
            }
        }

        @Override
        public Set<Map.Entry<K, V>> entrySet() {
            return new AbstractSet<Map.Entry<K, V>>() {
                @Override
                public Iterator<Map.Entry<K, V>> iterator() {
                    final Iterator<Map.Entry<K, V>> it = snapshot().iterator();
                    return new Iterator<Map.Entry<K, V>>() {
                        private Map.Entry<K, V> current;

                        @Override
                        public boolean hasNext() {
                            return it.hasNext();
                        }

                        @Override
                        public Map.Entry<K, V> next() {
                            current = it.next();
                            return current;
                        }

                        @Override
                        public void remove() {
                            if (current == null) {
                                throw new IllegalStateException();
                            }
                            SafeHashMap.this.remove(current.getKey());
                            current = null;
                        }
                    };
                }

                @Override
                public int size() {
                    return SafeHashMap.this.size();
                }

                @Override
                public void clear() {
                    SafeHashMap.this.clear();
                }
            };
        }

        @Override
        public Set<K> keySet() {
            return new AbstractSet<K>() {
                @Override
                public Iterator<K> iterator() {
                    final Iterator<Map.Entry<K, V>> it = entrySet().iterator();
                    return new Iterator<K>() {
                        @Override
                        public boolean hasNext() {
                            return it.hasNext();
                        }

                        @Override
                        public K next() {
                            return it.next().getKey();
                        }

                        @Override
                        public void remove() {
                            it.remove();
                        }
                    };
                }

                @Override
                public int size() {
                    return SafeHashMap.this.size();
                }

                @Override
                public boolean contains(Object o) {
                    return SafeHashMap.this.containsKey(o);
                }

                @Override
                public boolean remove(Object o) {
                    return SafeHashMap.this.remove(o) != null;
                }

                @Override
                public void clear() {
                    SafeHashMap.this.clear();
                }
            };
        }

        @Override
        public Collection<V> values() {
            return new AbstractCollection<V>() {
                @Override
                public Iterator<V> iterator() {
                    final Iterator<Map.Entry<K, V>> it = entrySet().iterator();
                    return new Iterator<V>() {
                        @Override
                        public boolean hasNext() {
                            return it.hasNext();
                        }

                        @Override
                        public V next() {
                            return it.next().getValue();
                        }

                        @Override
                        public void remove() {
                            it.remove();
                        }
                    };
                }

                @Override
                public int size() {
                    return SafeHashMap.this.size();
                }

                @Override
                public void clear() {
                    SafeHashMap.this.clear();
                }
            };
        }
    }
}
