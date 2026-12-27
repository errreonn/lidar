package com.lidarhorror.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;

/** Справочник сканера: управление, карты и крафт. */
public class GuideScreen extends Screen {
   private static final int W = 320, H = 236;
   private static final int ACCENT = 0xFF66E0FF, TEXT = 0xFFD8E6EE, DIM = 0xFF7F93A3;
   private static final String[] TABS = {"Управление", "Карты", "Крафт"};
   private static final String[] RECIPES = {
      "scanner", "corrupt_component_1", "corrupt_component_2", "corrupt_component_3",
      "memory_card_1", "memory_card_2", "memory_card_3",
      "perception_card_1", "perception_card_2", "perception_card_3",
      "speed_card_1", "speed_card_2", "speed_card_3",
      "size_card_1", "size_card_2", "size_card_3",
      "full_scan_card", "sphere_scan_card"
   };

   private final Screen parent;
   private int tab;
   private int page;

   public GuideScreen(Screen parent) {
      super(Component.literal("Справочник LiDAR"));
      this.parent = parent;
   }

   private int left() { return (this.width - W) / 2; }
   private int top() { return (this.height - H) / 2; }

   @Override
   protected void init() {
      for (int i = 0; i < TABS.length; i++) {
         int index = i;
         this.addRenderableWidget(Button.builder(Component.literal(TABS[i]), b -> {
            this.tab = index;
            this.rebuildWidgets();
         }).bounds(this.left() + 10 + i * 101, this.top() + 24, 98, 18).build()).active = this.tab != i;
      }
      if (this.tab == 2) {
         this.addRenderableWidget(Button.builder(Component.literal("<"), b -> this.turn(-1))
            .bounds(this.left() + 10, this.top() + H - 26, 30, 18).build());
         this.addRenderableWidget(Button.builder(Component.literal(">"), b -> this.turn(1))
            .bounds(this.left() + 44, this.top() + H - 26, 30, 18).build());
      }
      this.addRenderableWidget(Button.builder(Component.literal("Назад"), b -> this.onClose())
         .bounds(this.left() + W - 70, this.top() + H - 26, 60, 18).build());
   }

   private void turn(int step) {
      this.page = Math.floorMod(this.page + step, RECIPES.length);
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      int x = this.left(), y = this.top();
      g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF23485A);
      g.fillGradient(x, y, x + W, y + H, 0xF20B1218, 0xF2060A0E);
      g.fill(x, y, x + W, y + 2, ACCENT);
      g.drawCenteredString(this.font, this.title, x + W / 2, y + 9, ACCENT);
      if (this.tab == 0) {
         this.controls(g, x + 14, y + 52);
      } else if (this.tab == 1) {
         this.cards(g, x + 14, y + 52);
      } else {
         this.crafting(g, x, y, mouseX, mouseY);
      }
      super.render(g, mouseX, mouseY, partialTick);
   }

   private void controls(GuiGraphics g, int x, int y) {
      String[][] rows = {
         {"ЛКМ / " + ClientSetup.SCAN.getTranslatedKeyMessage().getString(), "локальный скан (удерживать)"},
         {ClientSetup.FULL_SCAN.getTranslatedKeyMessage().getString(), "полный скан (нужна карта)"},
         {ClientSetup.SPHERE_SCAN.getTranslatedKeyMessage().getString(), "скан 360° (нужна карта)"},
         {"Колёсико", "размер области"},
         {ClientSetup.CONE_UP.getTranslatedKeyMessage().getString() + "  " + ClientSetup.CONE_DOWN.getTranslatedKeyMessage().getString(), "угол сканера"},
         {ClientSetup.VHS.getTranslatedKeyMessage().getString(), "VHS-эффект"},
         {"Присесть + ПКМ", "слоты карт"},
         {"Кнопка сброса", "стереть точки из памяти"}
      };
      for (int i = 0; i < rows.length; i++) {
         g.fill(x, y + i * 18 - 3, x + 96, y + i * 18 + 11, 0xFF132833);
         g.drawString(this.font, rows[i][0], x + 4, y + i * 18, ACCENT, false);
         g.drawString(this.font, rows[i][1], x + 106, y + i * 18, TEXT, false);
      }
   }

   private void cards(GuiGraphics g, int x, int y) {
      String[][] rows = {
         {"Память", "точки дольше не гаснут"},
         {"Восприятие", "мир становится цветным"},
         {"Скорость", "больше точек в секунду"},
         {"Размер", "шире угол скана"},
         {"Полный скан", "весь экран за один проход"},
         {"Скан 360°", "всё вокруг тебя"}
      };
      for (int i = 0; i < rows.length; i++) {
         g.drawString(this.font, rows[i][0], x, y + i * 18, ACCENT, false);
         g.drawString(this.font, rows[i][1], x + 90, y + i * 18, TEXT, false);
      }
      int line = y + rows.length * 18 + 6;
      for (var part : this.font.split(Component.literal(
            "Уровни ставятся по порядку: I, II, III. Чтобы вынуть младшую карту, сначала вынь старшую. Открыть слоты: присесть + ПКМ со сканером."), W - 28)) {
         g.drawString(this.font, part, x, line, DIM, false);
         line += 11;
      }
   }

   private void crafting(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
      g.drawString(this.font, (this.page + 1) + " / " + RECIPES.length, x + 84, y + H - 21, DIM, false);
      if (this.minecraft.level == null) {
         return;
      }
      Recipe<?> recipe = this.minecraft.level.getRecipeManager()
         .byKey(new ResourceLocation("lidar", RECIPES[this.page])).orElse(null);
      if (recipe == null) {
         g.drawCenteredString(this.font, "Рецепт недоступен", x + W / 2, y + 100, DIM);
         return;
      }
      ItemStack result = recipe.getResultItem(this.minecraft.level.registryAccess());
      g.drawCenteredString(this.font, result.getHoverName(), x + W / 2, y + 52, TEXT);
      List<Ingredient> parts = recipe.getIngredients();
      int columns = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
      ItemStack hovered = ItemStack.EMPTY;
      for (int i = 0; i < 9; i++) {
         int sx = x + 76 + i % 3 * 26, sy = y + 72 + i / 3 * 26;
         this.slot(g, sx, sy);
         int column = i % 3, index = i / 3 * columns + column;
         if (column < columns && index < parts.size()) {
            ItemStack[] options = parts.get(index).getItems();
            if (options.length > 0) {
               ItemStack shown = options[(int)(System.currentTimeMillis() / 1000L % options.length)];
               g.renderItem(shown, sx + 3, sy + 3);
               if (mouseX >= sx && mouseX < sx + 22 && mouseY >= sy && mouseY < sy + 22) {
                  hovered = shown;
               }
            }
         }
      }
      g.drawString(this.font, "=>", x + 168, y + 105, ACCENT, false);
      this.slot(g, x + 198, y + 98);
      g.renderItem(result, x + 201, y + 101);
      if (mouseX >= x + 198 && mouseX < x + 220 && mouseY >= y + 98 && mouseY < y + 120) {
         hovered = result;
      }
      g.drawCenteredString(this.font, "Обычный верстак", x + W / 2, y + 160, DIM);
      if (!hovered.isEmpty()) {
         g.renderTooltip(this.font, hovered, mouseX, mouseY);
      }
   }

   private void slot(GuiGraphics g, int x, int y) {
      g.fill(x, y, x + 22, y + 22, 0xFF2D5B70);
      g.fill(x + 1, y + 1, x + 21, y + 21, 0xFF0C161D);
   }
}
