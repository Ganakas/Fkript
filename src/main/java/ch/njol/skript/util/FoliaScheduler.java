package ch.njol.skript.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import ch.njol.skript.command.CommandEvent;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

/**
 * Utility class that abstracts scheduling for both Folia and standard Bukkit servers.
 * <p>
 * On Folia, uses the regionized schedulers (GlobalRegionScheduler, RegionScheduler,
 * EntityScheduler, AsyncScheduler). On standard servers, falls back to BukkitScheduler.
 * <p>
 * This class is the central point for all scheduler interactions in the Folia-compatible Skript.
 */
public final class FoliaScheduler {

	private static final boolean IS_FOLIA;

	private static final @Nullable Method IS_TICK_THREAD_METHOD;

	static {
		boolean folia;
		Method tickThreadMethod = null;
		try {
			Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
			folia = true;
			try {
				Class<?> tickThreadClass = Class.forName("ca.spottedleaf.moonrise.common.util.TickThread");
				tickThreadMethod = tickThreadClass.getMethod("isTickThread");
			} catch (Exception ignored) {
			}
		} catch (ClassNotFoundException e) {
			folia = false;
		}
		IS_FOLIA = folia;
		IS_TICK_THREAD_METHOD = tickThreadMethod;
	}

	private FoliaScheduler() {
		throw new UnsupportedOperationException("Utility class");
	}

	/**
	 * @return Whether the server is running Folia.
	 */
	public static boolean isFolia() {
		return IS_FOLIA;
	}

	// =============================
	// Global Region Scheduler
	// =============================

	/**
	 * Runs a task on the global region (or main thread on non-Folia).
	 */
	public static void runGlobal(Plugin plugin, Runnable task) {
		if (IS_FOLIA) {
			Bukkit.getGlobalRegionScheduler().run(plugin, scheduledTask -> task.run());
		} else {
			Bukkit.getScheduler().runTask(plugin, task);
		}
	}

	/**
	 * Runs a task on the global region after a delay in ticks.
	 */
	public static void runGlobalLater(Plugin plugin, Runnable task, long delayTicks) {
		if (IS_FOLIA) {
			if (delayTicks <= 0) delayTicks = 1; // Folia requires delay >= 1
			Bukkit.getGlobalRegionScheduler().runDelayed(plugin, scheduledTask -> task.run(), delayTicks);
		} else {
			Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, task, delayTicks);
		}
	}

	/**
	 * Runs a repeating task on the global region.
	 * @param initialDelayTicks Delay before first execution (ticks).
	 * @param periodTicks Period between executions (ticks).
	 */
	public static CancellableTask runGlobalTimer(Plugin plugin, Runnable task, long initialDelayTicks, long periodTicks) {
		if (IS_FOLIA) {
			if (initialDelayTicks <= 0) initialDelayTicks = 1;
			if (periodTicks <= 0) periodTicks = 1;
			io.papermc.paper.threadedregions.scheduler.ScheduledTask scheduled =
				Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, scheduledTask -> task.run(), initialDelayTicks, periodTicks);
			return new FoliaCancellableTask(scheduled);
		} else {
			int id = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, task, initialDelayTicks, periodTicks);
			return new BukkitCancellableTask(id);
		}
	}

	// =============================
	// Region Scheduler (Location)
	// =============================

	/**
	 * Runs a task on the region that owns the given location.
	 */
	public static void runForLocation(Plugin plugin, Location location, Runnable task) {
		if (IS_FOLIA) {
			Bukkit.getRegionScheduler().run(plugin, location, scheduledTask -> task.run());
		} else {
			Bukkit.getScheduler().runTask(plugin, task);
		}
	}

	/**
	 * Runs a task on the region that owns the given location, after a delay.
	 */
	public static void runForLocationLater(Plugin plugin, Location location, Runnable task, long delayTicks) {
		if (IS_FOLIA) {
			if (delayTicks <= 0) delayTicks = 1;
			Bukkit.getRegionScheduler().runDelayed(plugin, location, scheduledTask -> task.run(), delayTicks);
		} else {
			Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, task, delayTicks);
		}
	}

	/**
	 * Runs a repeating task on the region that owns the given location.
	 */
	public static CancellableTask runForLocationTimer(Plugin plugin, Location location, Runnable task, long initialDelayTicks, long periodTicks) {
		if (IS_FOLIA) {
			if (initialDelayTicks <= 0) initialDelayTicks = 1;
			if (periodTicks <= 0) periodTicks = 1;
			io.papermc.paper.threadedregions.scheduler.ScheduledTask scheduled =
				Bukkit.getRegionScheduler().runAtFixedRate(plugin, location, scheduledTask -> task.run(), initialDelayTicks, periodTicks);
			return new FoliaCancellableTask(scheduled);
		} else {
			int id = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, task, initialDelayTicks, periodTicks);
			return new BukkitCancellableTask(id);
		}
	}

	/**
	 * Runs a task on the region that owns the given block.
	 */
	public static void runForBlock(Plugin plugin, Block block, Runnable task) {
		runForLocation(plugin, block.getLocation(), task);
	}

	/**
	 * Runs a delayed task on the region that owns the given block.
	 */
	public static void runForBlockLater(Plugin plugin, Block block, Runnable task, long delayTicks) {
		runForLocationLater(plugin, block.getLocation(), task, delayTicks);
	}

	// =============================
	// Entity Scheduler
	// =============================

	/**
	 * Runs a task on the region that owns the given entity.
	 * @param retired Runnable to execute if the entity is removed before the task runs, or null.
	 */
	public static void runForEntity(Plugin plugin, Entity entity, Runnable task, @Nullable Runnable retired) {
		if (IS_FOLIA) {
			entity.getScheduler().run(plugin, scheduledTask -> task.run(), retired);
		} else {
			Bukkit.getScheduler().runTask(plugin, task);
		}
	}

	/**
	 * Runs a task on the region that owns the given entity, after a delay.
	 */
	public static void runForEntityLater(Plugin plugin, Entity entity, Runnable task, @Nullable Runnable retired, long delayTicks) {
		if (IS_FOLIA) {
			if (delayTicks <= 0) delayTicks = 1;
			entity.getScheduler().runDelayed(plugin, scheduledTask -> task.run(), retired, delayTicks);
		} else {
			Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, task, delayTicks);
		}
	}

	/**
	 * Runs a repeating task on the region that owns the given entity.
	 */
	public static CancellableTask runForEntityTimer(Plugin plugin, Entity entity, Runnable task, @Nullable Runnable retired, long initialDelayTicks, long periodTicks) {
		if (IS_FOLIA) {
			if (initialDelayTicks <= 0) initialDelayTicks = 1;
			if (periodTicks <= 0) periodTicks = 1;
			io.papermc.paper.threadedregions.scheduler.ScheduledTask scheduled =
				entity.getScheduler().runAtFixedRate(plugin, scheduledTask -> task.run(), retired, initialDelayTicks, periodTicks);
			return new FoliaCancellableTask(scheduled);
		} else {
			int id = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, task, initialDelayTicks, periodTicks);
			return new BukkitCancellableTask(id);
		}
	}

	// =============================
	// Async Scheduler
	// =============================

	/**
	 * Runs a task asynchronously.
	 */
	public static void runAsync(Plugin plugin, Runnable task) {
		if (IS_FOLIA) {
			Bukkit.getAsyncScheduler().runNow(plugin, scheduledTask -> task.run());
		} else {
			Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
		}
	}

	/**
	 * Runs a task asynchronously after a delay.
	 */
	public static void runAsyncLater(Plugin plugin, Runnable task, long delayTicks) {
		if (IS_FOLIA) {
			long delayMs = delayTicks * 50; // 1 tick = 50ms
			if (delayMs <= 0) delayMs = 1;
			Bukkit.getAsyncScheduler().runDelayed(plugin, scheduledTask -> task.run(), delayMs, TimeUnit.MILLISECONDS);
		} else {
			Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, task, delayTicks);
		}
	}

	/**
	 * Runs a repeating task asynchronously.
	 */
	public static CancellableTask runAsyncTimer(Plugin plugin, Runnable task, long initialDelayTicks, long periodTicks) {
		if (IS_FOLIA) {
			long delayMs = initialDelayTicks * 50;
			long periodMs = periodTicks * 50;
			if (delayMs <= 0) delayMs = 1;
			if (periodMs <= 0) periodMs = 50;
			io.papermc.paper.threadedregions.scheduler.ScheduledTask scheduled =
				Bukkit.getAsyncScheduler().runAtFixedRate(plugin, scheduledTask -> task.run(), delayMs, periodMs, TimeUnit.MILLISECONDS);
			return new FoliaCancellableTask(scheduled);
		} else {
			int id = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, initialDelayTicks, periodTicks).getTaskId();
			return new BukkitCancellableTask(id);
		}
	}

	// =============================
	// Cancel all tasks
	// =============================

	/**
	 * Cancels all tasks owned by the given plugin.
	 */
	public static void cancelAllTasks(Plugin plugin) {
		if (IS_FOLIA) {
			Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
			Bukkit.getAsyncScheduler().cancelTasks(plugin);
			// Note: Entity and Region scheduler tasks cannot be bulk cancelled in Folia.
			// They are cancelled individually or when entities/chunks unload.
		} else {
			Bukkit.getScheduler().cancelTasks(plugin);
		}
	}

	// =============================
	// Thread checks
	// =============================

	/**
	 * Checks if the current thread is the "tick thread" for the given entity.
	 * On non-Folia servers, this checks if we're on the main thread.
	 */
	public static boolean isOwnedByCurrentRegion(Entity entity) {
		if (IS_FOLIA) {
			return Bukkit.isOwnedByCurrentRegion(entity);
		} else {
			return Bukkit.isPrimaryThread();
		}
	}

	/**
	 * Checks if the current thread is the "tick thread" for the given location.
	 * On non-Folia servers, this checks if we're on the main thread.
	 */
	public static boolean isOwnedByCurrentRegion(Location location) {
		if (IS_FOLIA) {
			return Bukkit.isOwnedByCurrentRegion(location);
		} else {
			return Bukkit.isPrimaryThread();
		}
	}

	/**
	 * Checks if the current thread is the "tick thread" for the given block.
	 * On non-Folia servers, this checks if we're on the main thread.
	 */
	public static boolean isOwnedByCurrentRegion(World world, int chunkX, int chunkZ) {
		if (IS_FOLIA) {
			return Bukkit.isOwnedByCurrentRegion(world, chunkX, chunkZ);
		} else {
			return Bukkit.isPrimaryThread();
		}
	}

	/**
	 * On non-Folia: equivalent to Bukkit.isPrimaryThread().
	 * On Folia: always returns false since there is no single primary thread.
	 * Use the location/entity-specific overloads when possible.
	 */
	public static boolean isOnMainThread() {
		if (IS_FOLIA) {
			// Folia has no single main thread. This is best-effort for code that
			// doesn't have a location/entity context.
			return false;
		}
		return Bukkit.isPrimaryThread();
	}

	/**
	 * Checks if the current thread is any tick thread (region, global, or entity).
	 * On non-Folia: equivalent to Bukkit.isPrimaryThread().
	 * On Folia: uses TickThread.isTickThread() to detect any region scheduler thread.
	 * This is safe to use to determine if execution is "synchronous" for Folia purposes.
	 */
	public static boolean isOnTickThread() {
		if (!IS_FOLIA) {
			return Bukkit.isPrimaryThread();
		}
		if (IS_TICK_THREAD_METHOD != null) {
			try {
				return (Boolean) IS_TICK_THREAD_METHOD.invoke(null);
			} catch (Exception ignored) {
			}
		}
		// Fallback: check thread name
		return Thread.currentThread().getName().startsWith("Region Scheduler Thread");
	}

	// =============================
	// Event-aware scheduling
	// =============================

	/**
	 * Extracts a Player from an Event, if present.
	 * Checks PlayerEvent, EntityEvent (if entity is Player), and common patterns.
	 */
	public static @Nullable Player getInvolvedPlayer(Event event) {
		if (event instanceof PlayerEvent) {
			return ((PlayerEvent) event).getPlayer();
		}
		if (event instanceof EntityEvent) {
			Entity entity = ((EntityEvent) event).getEntity();
			if (entity instanceof Player) {
				return (Player) entity;
			}
		}
		// Handle Skript command events (ScriptCommandEvent extends CommandEvent)
		if (event instanceof CommandEvent) {
			CommandSender sender = ((CommandEvent) event).getSender();
			if (sender instanceof Player) {
				return (Player) sender;
			}
		}
		return null;
	}

	/**
	 * Runs a delayed task on the appropriate scheduler for the given event:
	 * - If a Player can be extracted from the event, uses the entity scheduler.
	 * - Otherwise, uses the global region scheduler.
	 * On non-Folia, always uses BukkitScheduler.
	 */
	public static void runForEventLater(Plugin plugin, Event event, Runnable task, long delayTicks) {
		if (IS_FOLIA) {
			Player player = getInvolvedPlayer(event);
			if (player != null && player.isOnline()) {
				runForEntityLater(plugin, player, task, null, delayTicks);
			} else {
				runGlobalLater(plugin, task, delayTicks);
			}
		} else {
			runGlobalLater(plugin, task, delayTicks);
		}
	}

	// =============================
	// CancellableTask abstraction
	// =============================

	/**
	 * A task handle that can be cancelled and queried for status,
	 * abstracting differences between Bukkit and Folia schedulers.
	 */
	public interface CancellableTask {
		/** Cancel this task. */
		void cancel();
		/** Whether the task is still scheduled or running. */
		boolean isAlive();
	}

	/**
	 * Bukkit implementation backed by an int task ID.
	 */
	private static class BukkitCancellableTask implements CancellableTask {
		private int taskId;

		BukkitCancellableTask(int taskId) {
			this.taskId = taskId;
		}

		@Override
		public void cancel() {
			if (taskId != -1) {
				Bukkit.getScheduler().cancelTask(taskId);
				taskId = -1;
			}
		}

		@Override
		public boolean isAlive() {
			return taskId != -1 && (Bukkit.getScheduler().isQueued(taskId) || Bukkit.getScheduler().isCurrentlyRunning(taskId));
		}
	}

	/**
	 * Folia implementation backed by a Folia ScheduledTask.
	 */
	private static class FoliaCancellableTask implements CancellableTask {
		private final io.papermc.paper.threadedregions.scheduler.ScheduledTask task;

		FoliaCancellableTask(io.papermc.paper.threadedregions.scheduler.ScheduledTask task) {
			this.task = task;
		}

		@Override
		public void cancel() {
			task.cancel();
		}

		@Override
		public boolean isAlive() {
			io.papermc.paper.threadedregions.scheduler.ScheduledTask.ExecutionState state = task.getExecutionState();
			return state == io.papermc.paper.threadedregions.scheduler.ScheduledTask.ExecutionState.IDLE
				|| state == io.papermc.paper.threadedregions.scheduler.ScheduledTask.ExecutionState.RUNNING;
		}
	}

}
