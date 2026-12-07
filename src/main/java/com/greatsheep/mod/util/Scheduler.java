package com.greatsheep.mod.util;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Tiny server-thread delayed task scheduler. */
public class Scheduler {
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> ADD = new ArrayList<>();

    private static class Task {
        int ticks;
        final Runnable r;
        Task(int t, Runnable r) { this.ticks = t; this.r = r; }
    }

    public static void schedule(int delay, Runnable r) {
        synchronized (ADD) { ADD.add(new Task(Math.max(1, delay), r)); }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        synchronized (ADD) { TASKS.addAll(ADD); ADD.clear(); }
        Iterator<Task> it = TASKS.iterator();
        List<Runnable> run = new ArrayList<>();
        while (it.hasNext()) {
            Task t = it.next();
            if (--t.ticks <= 0) { run.add(t.r); it.remove(); }
        }
        for (Runnable r : run) {
            try { r.run(); } catch (Exception ex) { ex.printStackTrace(); }
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent e) {
        TASKS.clear();
        synchronized (ADD) { ADD.clear(); }
    }
}
