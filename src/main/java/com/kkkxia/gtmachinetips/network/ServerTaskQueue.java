package com.kkkxia.gtmachinetips.network;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.kkkxia.gtmachinetips.GTMachineTips;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class ServerTaskQueue {

    private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<>();

    public static void enqueue(Runnable task) {
        TASKS.add(task);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Runnable task;
        while ((task = TASKS.poll()) != null) {
            try {
                task.run();
            } catch (Throwable t) {
                GTMachineTips.LOG.error("Error while handling a queued server task", t);
            }
        }
    }
}
