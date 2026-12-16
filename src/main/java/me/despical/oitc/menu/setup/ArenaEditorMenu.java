package me.despical.oitc.menu.setup;

import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.menu.AbstractMenu;
import me.despical.oitc.menu.setup.components.MainMenuComponents;
import me.despical.oitc.menu.setup.components.ModeComponents;
import me.despical.oitc.menu.setup.components.PlayerAmountComponents;
import me.despical.oitc.user.User;

public class ArenaEditorMenu extends AbstractMenu {
   public ArenaEditorMenu(Main plugin, User user, Arena arena) {
      super(plugin, user, arena, "          OITC Arena Editor", 5);
      this.injectComponents();
   }

   private void injectComponents() {
      MainMenuComponents mainMenuComponents = new MainMenuComponents(this);
      mainMenuComponents.registerComponents(this.paginatedPane);
      ModeComponents modeComponents = new ModeComponents(this);
      modeComponents.registerComponents(this.paginatedPane);
      PlayerAmountComponents playerAmountComponents = new PlayerAmountComponents(this);
      playerAmountComponents.registerComponents(this.paginatedPane);
   }
}
