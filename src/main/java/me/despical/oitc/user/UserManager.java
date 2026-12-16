package me.despical.oitc.user;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.user.data.AbstractDatabase;
import me.despical.oitc.user.data.FlatFileStatistics;
import me.despical.oitc.user.data.MySQLStatistics;
import org.bukkit.entity.Player;

public class UserManager {
   private final Map<UUID, User> users = new HashMap();
   private final AbstractDatabase database;

   public UserManager(Main plugin) {
      this.database = (AbstractDatabase)(plugin.getOption(ConfigPreferences.Option.DATABASE_ENABLED) ? new MySQLStatistics() : new FlatFileStatistics());
      plugin.getServer().getOnlinePlayers().forEach(this::addUser);
   }

   public User getUser(Player player) {
      User user = (User)this.users.get(player.getUniqueId());
      return user != null ? user : this.addUser(player);
   }

   public Set<User> getUsers(Arena arena) {
      return (Set)arena.getPlayers().stream().map(this::getUser).collect(Collectors.toSet());
   }

   public Set<User> getUsers() {
      return Collections.unmodifiableSet(new HashSet(this.users.values()));
   }

   public void saveAllStatistic(User user) {
      this.database.saveAllStatistic(user);
   }

   public void loadStatistics(Player player) {
      this.database.loadStatistics(this.getUser(player));
   }

   public User addUser(Player player) {
      User user = new User(player);
      this.database.loadStatistics(user);
      this.users.put(player.getUniqueId(), user);
      return user;
   }

   public void removeUser(Player player) {
      this.users.remove(player.getUniqueId());
   }

   public AbstractDatabase getDatabase() {
      return this.database;
   }
}
