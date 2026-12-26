package su.funtime.permitems;

import net.luckperms.api.LuckPermsProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import su.funtime.permitems.api.FunPermItemsAPI;
import su.funtime.permitems.command.ModifiersCommand;
import su.funtime.permitems.command.PluginCommand;
import su.funtime.permitems.configuration.PluginConfiguration;
import su.funtime.permitems.hook.AntiRelogHook;
import su.funtime.permitems.hook.LuckPermsHook;
import su.funtime.permitems.item.PermItemManager;
import su.funtime.permitems.item.activation.ActivationManager;
import su.funtime.permitems.item.permission.PermissionManager;
import su.funtime.permitems.listener.ItemListener;

import java.io.File;
import java.util.Objects;

public final class FunPermItems extends JavaPlugin {
    private PermItemManager manager;

    @Override
    public void onEnable() {
        for (String file : new String[]{"config.yml", "messages.yml", "menus/confirm.json"}) {
            if (!new File(getDataFolder(), file).exists()) saveResource(file, false);
        }
        var plugins = getServer().getPluginManager();
        var combat = plugins.getPlugin("AntiRelog");
        var hook = new AntiRelogHook(combat);
        var permissions = new PermissionManager(new LuckPermsHook(LuckPermsProvider.get()));
        manager = new PermItemManager(this, new PluginConfiguration(getDataFolder()), permissions);
        plugins.registerEvents(new ItemListener(manager, new ActivationManager(manager, hook)), this);
        Objects.requireNonNull(getCommand("modifiers")).setExecutor(new ModifiersCommand(manager));
        Objects.requireNonNull(getCommand("funpermitems")).setExecutor(new PluginCommand(manager));
        getServer().getServicesManager().register(FunPermItemsAPI.class, manager, this, ServicePriority.Normal);
    }

    @Override
    public void onDisable() {
        if (manager != null) manager.close();
    }
}
