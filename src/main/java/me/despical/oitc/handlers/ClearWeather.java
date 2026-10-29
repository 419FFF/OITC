/*
 * OITC - Kill your opponents and reach 25 points to win!
 * Copyright (C) 2024 Despical
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package me.despical.oitc.handlers;

import me.despical.oitc.Main;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * Keeps every loaded world clear. The 1.8 server jar ignores doWeatherCycle,
 * so the gamerule alone does not stop rain.
 */
public class ClearWeather implements Listener {

	/** Ticks of clear weather written back when the remaining duration runs low. About one hour. */
	private static final int CLEAR_DURATION = 20 * 60 * 60;

	private final Main plugin;

	public ClearWeather(Main plugin) {
		this.plugin = plugin;
		plugin.getServer().getPluginManager().registerEvents(this, plugin);
		keepClear();
		plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
			@Override
			public void run() {
				keepClear();
			}
		}, 10L, 10L);
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onWeather(WeatherChangeEvent event) {
		if (!event.toWeatherState()) {
			return;
		}

		event.setCancelled(true);
		// The cycle already zeroed the duration. Push it back out so the next tick does not try again.
		event.getWorld().setWeatherDuration(CLEAR_DURATION);
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onThunder(ThunderChangeEvent event) {
		if (!event.toThunderState()) {
			return;
		}

		event.setCancelled(true);
		event.getWorld().setThunderDuration(0);
	}

	@EventHandler
	public void onWorldLoad(WorldLoadEvent event) {
		forceClear(event.getWorld());
	}

	private void keepClear() {
		for (World world : Bukkit.getWorlds()) {
			forceClear(world);
		}
	}

	private void forceClear(World world) {
		if (world == null) {
			return;
		}

		if (world.isThundering()) {
			world.setThundering(false);
		}

		if (world.hasStorm()) {
			world.setStorm(false);
		}

		if (world.getThunderDuration() > 0) {
			world.setThunderDuration(0);
		}

		if (world.getWeatherDuration() != CLEAR_DURATION) {
			world.setWeatherDuration(CLEAR_DURATION);
		}
	}
}
