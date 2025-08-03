package cc.reconnected.botrcc;

import com.github.retrooper.packetevents.PacketEvents;
import com.google.inject.Inject;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.plugin.Dependency;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import dev.dejvokep.boostedyaml.YamlDocument;
import io.github.retrooper.packetevents.velocity.factory.VelocityPacketEventsBuilder;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

import static com.google.common.io.Resources.getResource;

@Plugin(
        id = "rcc-bot",
        name = "rcc-bot",
        version = "0.1",
        description = "ReconnectedCC's bot routing plugin",
        authors = {"Sophie", "and contributors"},
        dependencies = {
                @Dependency(id = "luckperms"), // TODO: shade these in
                @Dependency(id = "packetevents"),
        }
)
public class Bot {
    public static ProxyServer server; // Defined in Bot$
    public static Logger logger; // Defined in Bot$
    public static PluginContainer plugin; // Defined in Bot$onProxyInitialization
    public static LuckPerms luckPerms; // Defined in Bot$onProxyInitialization
    public static YamlDocument config; // Defined in $Bot

    public static int botViewDistance; // Defined in $Bot
    public static int botSimulationDistance; // Defined in $Bot

    public static Set<UUID> playersMarkedAsBots = new HashSet<UUID>();

    private Node botNode; // Defined in Bot$onProxyInitialization

    public static Boolean debug; // Defined in $Bot

    @Inject
    public Bot(@DataDirectory Path dataDirectory, ProxyServer server, Logger logger) {
        Bot.server = server;
        Bot.logger = logger;
        try {
            Bot.config = YamlDocument.create(dataDirectory.resolve("config.yaml").toFile(),
                    Objects.requireNonNull(getClass().getResourceAsStream("/config.yaml")));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        Bot.botViewDistance = Bot.config.getInt("viewDistance");
        Bot.botSimulationDistance = Bot.config.getInt("simulationDistance");
        Bot.debug = Bot.config.getBoolean("debug");

    }


    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        Bot.plugin = Bot.server.getPluginManager().getPlugin(this.getClass().getAnnotation(Plugin.class).id()).get();

        PacketEvents.setAPI(VelocityPacketEventsBuilder.build(Bot.server, Bot.plugin, logger, null));
        PacketEvents.getAPI().getEventManager().registerListener(new Packets());

        botNode = Node.builder(Bot.config.getString("permission")).build();
        Bot.luckPerms = LuckPermsProvider.get();

    }

    @Subscribe
    public void onPlayerLeave(DisconnectEvent event) {
        if(event.getLoginStatus() == DisconnectEvent.LoginStatus.PRE_SERVER_JOIN) {
            // Let the server that the user is joining decide what to do in onPlayerJoin.
            //
            // Most likely, this could happen due to something like
            // 1. Player joining server straight into `survival`
            // 2. Player getting kicked from survival into `lobby
            //    Here this return would happen. We cannot call this "leaving" the server yet. The player is still marked as a bot.
            // 3. Player rejoins `survival`·
            //
            // In short, this function has to be called ONLY when the player has COMPLETELY left the server.
            logger.info("onPlayerLeave ignored due to DisconnectEvent being " + event.getLoginStatus() + ".");
            return;
        }

        Player player = event.getPlayer();

        if(player.hasPermission(Bot.config.getString("permission"))) {
            User user = luckPerms.getUserManager().getUser(player.getUniqueId());
            if (user == null) {
                logger.error("Luckperms user missing on DisconnectEvent. [1]");
                return;
            }
            user.data().remove(botNode);
            luckPerms.getUserManager().saveUser(user);
        }

        playersMarkedAsBots.remove(player.getUniqueId());
    }
    @Subscribe
    public void onPlayerJoin(ServerPreConnectEvent event) {
        Player player = event.getPlayer();

        boolean isPlayerBot = false;

        Optional<String> vhost = event.getPlayer().getRawVirtualHost();

        if(vhost.isPresent()) {
            if(vhost.get().equals(Bot.config.getString("vhost"))) {
                isPlayerBot = true;
            }
        }

        if(isPlayerBot) { // Player is bot
            if(player.hasPermission(Bot.config.getString("permission"))) { // Somehow, player was already marked as a bot. Mark it.
                playersMarkedAsBots.add(player.getUniqueId());
            } else { // Player isn't marked yet. Mark, and add permission group.
                playersMarkedAsBots.add(player.getUniqueId());
                User user = luckPerms.getUserManager().getUser(player.getUniqueId());
                if(user == null) {
                    logger.error("Luckperms user missing on ServerPreConnectEvent. [1]");
                    return;
                }
                user.data().add(botNode);
                luckPerms.getUserManager().saveUser(user);
            }
        } else {
            if(player.hasPermission(Bot.config.getString("permission"))) { // Obviously, this is impossible. On player leave I should be removing group.bot, but I never did
                User user = luckPerms.getUserManager().getUser(player.getUniqueId());
                if(user == null) {
                    logger.error("Luckperms user missing on ServerPreConnectEvent. [2]");
                    return;
                }
                user.data().remove(botNode);
                luckPerms.getUserManager().saveUser(user);
            }

            playersMarkedAsBots.remove(player.getUniqueId());
        }
    }
}