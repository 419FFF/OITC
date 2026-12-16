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

package me.despical.oitc.arena;

import java.util.Locale;

/**
 * Size preset for an arena. Each mode is its own selector group.
 */
public enum ArenaMode {

	SOLOS("solos", "Solos", 6),
	ONE_V_ONE("1v1", "1v1", 2),
	DUOS("duos", "Duos", 12);

	private final String id;
	private final String displayName;
	private final int maximumPlayers;

	ArenaMode(String id, String displayName, int maximumPlayers) {
		this.id = id;
		this.displayName = displayName;
		this.maximumPlayers = maximumPlayers;
	}

	public String getId() {
		return id;
	}

	public String getDisplayName() {
		return displayName;
	}

	public int getMaximumPlayers() {
		return maximumPlayers;
	}

	public static ArenaMode fromString(String raw) {
		if (raw == null || raw.trim().isEmpty()) {
			return null;
		}

		String value = raw.trim().toLowerCase(Locale.ENGLISH).replace("_", "").replace("-", "").replace(" ", "");

		if (value.equals("solo") || value.equals("solos") || value.equals("ffa")) {
			return SOLOS;
		}

		if (value.equals("1v1") || value.equals("onevone") || value.equals("duel") || value.equals("duels")) {
			return ONE_V_ONE;
		}

		if (value.equals("duo") || value.equals("duos") || value.equals("2v2")) {
			return DUOS;
		}

		return null;
	}

	/**
	 * Picks the preset that fits an older arena that has no mode saved.
	 */
	public static ArenaMode fromMaximum(int maximumPlayers) {
		if (maximumPlayers <= ONE_V_ONE.maximumPlayers) {
			return ONE_V_ONE;
		}

		if (maximumPlayers <= SOLOS.maximumPlayers) {
			return SOLOS;
		}

		return DUOS;
	}
}
