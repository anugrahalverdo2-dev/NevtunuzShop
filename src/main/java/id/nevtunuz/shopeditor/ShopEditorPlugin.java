package id.nevtunuz.shopeditor;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;

public final class ShopEditorPlugin extends JavaPlugin implements Listener {
private NamespacedKey actionKey;
private final Map<UUID, Session> sessions = new HashMap<>();
private File shopDir, mainFile;
private Economy economy;

@Override public void onEnable() {  
    actionKey = new NamespacedKey(this, "editor_action");  
    RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);  
    if (rsp != null) economy = rsp.getProvider();  
    if (economy == null) getLogger().warning("Vault loaded, but no Economy provider is registered. Shop price editing works; player transactions need an economy provider.");  
    getServer().getPluginManager().registerEvents(this, this);  
    if (getCommand("shopedit") != null) getCommand("shopedit").setExecutor(this::command);  
    shopDir = new File(getServer().getPluginsFolder(), "DonutCore/Shop");  
    mainFile = new File(shopDir, "config.yml");  
    getLogger().info("Shop Editor enabled. Shop folder: " + shopDir.getAbsolutePath());  
}  

private boolean command(CommandSender sender, Command cmd, String label, String[] args) {  
    if (!(sender instanceof Player p)) { sender.sendMessage("Only players can use the GUI."); return true; }  
    if (!p.isOp() && !p.hasPermission("nevtunuz.shopedit")) { p.sendMessage(ChatColor.RED + "OP only."); return true; }  
    if (!mainFile.exists()) { p.sendMessage(ChatColor.RED + "DonutCore Shop config not found: " + mainFile); return true; }  
    p.sendMessage(ChatColor.GREEN + "Vault Economy: " + (economy != null ? economy.getName() : "provider not found"));  
    openCategories(p); return true;  
}  

private void openCategories(Player p) {  
    YamlConfiguration main = load(mainFile);  
    Inventory inv = Bukkit.createInventory(null, 27, ChatColor.DARK_GREEN + "Nevtunuz Shop Editor | Categories");  
    if (economy != null) inv.setItem(4, button(Material.GOLD_INGOT, "§6Vault Economy: " + economy.getName(), "noop"));  
    inv.setItem(22, button(Material.EMERALD, "§aAdd item from hand", "addhand"));  
    inv.setItem(26, button(Material.BARRIER, "§cClose", "close"));  
    var sec = main.getConfigurationSection("main-inventory.categories");  
    if (sec != null) for (String id : sec.getKeys(false)) {  
        String path = "main-inventory.categories." + id;  
        Material mat = material(main.getString(path + ".material", "CHEST"));  
        String file = main.getString(path + ".category", id + ".yml");  
        inv.setItem(Math.max(0, Math.min(26, main.getInt(path + ".slot", 0))), button(mat, "§e" + main.getString(path + ".displayName", id), "cat:" + file));  
    }  
    sessions.put(p.getUniqueId(), new Session("categories", null, null)); p.openInventory(inv);  
}  

private void openItems(Player p, String categoryFile) {  
    File f = new File(new File(shopDir, "categories"), categoryFile);  
    if (!f.exists()) { p.sendMessage(ChatColor.RED + "Category file not found: " + categoryFile); return; }  
    YamlConfiguration y = load(f); Inventory inv = Bukkit.createInventory(null, 54, ChatColor.DARK_GREEN + "Shop Editor | " + categoryFile);  
    var sec = y.getConfigurationSection("items");  
    if (sec != null) for (String id : sec.getKeys(false)) {  
        String path = "items." + id; Material m = material(y.getString(path + ".material", "CHEST"));  
        int slot = y.getInt(path + ".slot", 0); if (slot < 0 || slot > 44) slot = 0;  
        ItemStack item = button(m, "§e" + y.getString(path + ".displayName", id), "item:" + categoryFile + ":" + id);  
        ItemMeta meta = item.getItemMeta(); List<String> lore = new ArrayList<>(); lore.add("§7Price: §a$" + y.getDouble(path + ".price", 0)); lore.add("§7Stack: §f" + y.getInt(path + ".max-stack", 64)); lore.add("§8Click to edit"); meta.setLore(lore); item.setItemMeta(meta); inv.setItem(slot, item);  
    }  
    inv.setItem(45, button(Material.ARROW, "§eBack", "back")); inv.setItem(49, button(Material.LIME_DYE, "§aAdd item from hand", "addhand:" + categoryFile)); inv.setItem(53, button(Material.BARRIER, "§cClose", "close"));  
    sessions.put(p.getUniqueId(), new Session("items", categoryFile, null)); p.openInventory(inv);  
}  

private void openItemSettings(Player p, String cat, String id) {  
    File f = new File(new File(shopDir, "categories"), cat); YamlConfiguration y = load(f); String path = "items." + id;  
    Inventory inv = Bukkit.createInventory(null, 27, ChatColor.DARK_GREEN + "Edit Item | " + id);  
    inv.setItem(4, button(material(y.getString(path + ".material", "CHEST")), "§e" + y.getString(path + ".displayName", id), "noop"));  
    inv.setItem(10, button(Material.GOLD_INGOT, "§aPrice +100", "price:" + cat + ":" + id + ":100"));  
    inv.setItem(11, button(Material.IRON_INGOT, "§cPrice -100", "price:" + cat + ":" + id + ":-100"));  
    inv.setItem(13, button(Material.NAME_TAG, "§eRename from held item", "rename:" + cat + ":" + id));  
    inv.setItem(15, button(Material.HOPPER, "§eSet slot from click", "slot:" + cat + ":" + id));  
    inv.setItem(18, button(Material.ARROW, "§eBack to category", "cat:" + cat));  
    inv.setItem(22, button(Material.REDSTONE, "§cDelete item", "delete:" + cat + ":" + id));  
    inv.setItem(26, button(Material.BARRIER, "§cClose", "close")); sessions.put(p.getUniqueId(), new Session("settings", cat, id)); p.openInventory(inv);  
}  

@EventHandler public void onClick(InventoryClickEvent e) {  
    if (!(e.getWhoClicked() instanceof Player p)) return; Session s = sessions.get(p.getUniqueId()); if (s == null) return;  
    if (e.getView().getTopInventory() != e.getClickedInventory() || e.getClickedInventory() == null) return;  
    e.setCancelled(true); ItemStack clicked = e.getCurrentItem(); if (clicked == null || !clicked.hasItemMeta()) return;  
    String action = clicked.getItemMeta().getPersistentDataContainer().get(actionKey, PersistentDataType.STRING); if (action == null) return;  
    if (action.equals("close")) { p.closeInventory(); sessions.remove(p.getUniqueId()); }  
    else if (action.equals("back")) openCategories(p);  
    else if (action.startsWith("cat:")) openItems(p, action.substring(4));  
    else if (action.startsWith("item:")) { String[] a = action.split(":", 3); if (a.length == 3) openItemSettings(p, a[1], a[2]); }  
    else if (action.startsWith("addhand")) { String cat = action.contains(":") ? action.substring(action.indexOf(':') + 1) : null; addHeld(p, cat); }  
    else if (action.startsWith("price:")) changePrice(p, action);  
    else if (action.startsWith("delete:")) deleteItem(p, action);  
    else if (action.startsWith("rename:")) renameFromHand(p, action);  
    else if (action.startsWith("slot:")) { p.sendMessage("§eUntuk slot, klik item di kategori lalu gunakan posisi kosong pada GUI. Fitur pindah slot langsung akan ditambahkan pada versi berikutnya."); }  
}  

@EventHandler public void onDrag(InventoryDragEvent e) { if (sessions.containsKey(e.getWhoClicked().getUniqueId())) e.setCancelled(true); }  
@EventHandler public void onClose(InventoryCloseEvent e) { if (e.getPlayer() instanceof Player p && !e.getView().getTitle().contains("Shop Editor") && !e.getView().getTitle().contains("Edit Item")) sessions.remove(p.getUniqueId()); }  

private void addHeld(Player p, String category) {  
    ItemStack held = p.getInventory().getItemInMainHand(); if (held.getType() == Material.AIR) { p.sendMessage("§cPegang item di tangan utama dulu."); return; }  
    if (category == null || category.isBlank()) { p.sendMessage("§ePilih kategori dahulu, lalu klik Add item from hand."); return; }  
    File f = new File(new File(shopDir, "categories"), category); YamlConfiguration y = load(f); String id = held.getType().name().toLowerCase(Locale.ROOT).replace('_','-'); int n = 2; while (y.contains("items." + id)) id = held.getType().name().toLowerCase(Locale.ROOT) + "-" + n++;  
    String path = "items." + id; y.set(path + ".slot", firstFreeSlot(y)); y.set(path + ".purchase-inventory-title", "BUYING " + held.getType().name()); y.set(path + ".displayName", held.hasItemMeta() && held.getItemMeta().hasDisplayName() ? held.getItemMeta().getDisplayName() : "&f" + held.getType().name()); y.set(path + ".material", held.getType().name()); y.set(path + ".price", 100); y.set(path + ".max-stack", held.getMaxStackSize()); saveWithBackup(f, y); p.sendMessage("§aAdded " + id + " to " + category + " at default price $100. Edit price in GUI."); openItems(p, category);  
}  

private void changePrice(Player p, String a) { String[] x = a.split(":"); File f = new File(new File(shopDir, "categories"), x[1]); YamlConfiguration y = load(f); String path = "items." + x[2] + ".price"; double v = Math.max(0, y.getDouble(path) + Double.parseDouble(x[3])); y.set(path, v); saveWithBackup(f,y); p.sendMessage("§aPrice saved: $" + v); openItemSettings(p,x[1],x[2]); }  
private void deleteItem(Player p, String a) { String[] x = a.split(":"); File f = new File(new File(shopDir, "categories"), x[1]); YamlConfiguration y = load(f); y.set("items." + x[2], null); saveWithBackup(f,y); p.sendMessage("§aItem deleted."); openItems(p,x[1]); }  
private void renameFromHand(Player p, String a) { ItemStack held=p.getInventory().getItemInMainHand(); if(held.getType()==Material.AIR){p.sendMessage("§cHold a named item first.");return;} String[] x=a.split(":"); File f=new File(new File(shopDir,"categories"),x[1]); YamlConfiguration y=load(f); String name=held.hasItemMeta()&&held.getItemMeta().hasDisplayName()?held.getItemMeta().getDisplayName():held.getType().name(); y.set("items."+x[2]+".displayName",name); saveWithBackup(f,y); p.sendMessage("§aDisplay name updated."); openItemSettings(p,x[1],x[2]); }  
private int firstFreeSlot(YamlConfiguration y) { Set<Integer> used=new HashSet<>(); var sec=y.getConfigurationSection("items"); if(sec!=null) for(String k:sec.getKeys(false)) used.add(y.getInt("items."+k+".slot",-1)); for(int i=0;i<45;i++) if(!used.contains(i)) return i; return 0; }  
private YamlConfiguration load(File f) { return YamlConfiguration.loadConfiguration(f); }  
private void saveWithBackup(File f, YamlConfiguration y) { try { if(f.exists()) Files.copy(f.toPath(),new File(f.getParentFile(),f.getName()+".bak").toPath(),StandardCopyOption.REPLACE_EXISTING); y.save(f); } catch(IOException ex){getLogger().severe("Cannot save "+f+": "+ex.getMessage());} }  
private Material material(String s) { Material m=Material.matchMaterial(s==null?"CHEST":s); return m==null?Material.CHEST:m; }  
private ItemStack button(Material mat, String name, String action) { ItemStack it=new ItemStack(mat); ItemMeta meta=it.getItemMeta(); meta.setDisplayName(name); meta.getPersistentDataContainer().set(actionKey,PersistentDataType.STRING,action); it.setItemMeta(meta); return it; }  
private record Session(String mode, String category, String item) {}

}
