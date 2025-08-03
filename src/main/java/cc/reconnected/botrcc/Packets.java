package cc.reconnected.botrcc;

import com.github.retrooper.packetevents.event.*;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.wrapper.configuration.client.WrapperConfigClientSettings;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientSettings;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerJoinGame;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateSimulationDistance;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateViewDistance;

public class Packets extends PacketListenerAbstract {
    public Packets() {
        super(PacketListenerPriority.HIGHEST);
    }
    @Override
    public void onPacketSend(PacketSendEvent event) {
        User user = event.getUser();
        if (!Bot.playersMarkedAsBots.contains(user.getUUID())) return;

        if (event.getPacketType() == PacketType.Play.Server.UPDATE_SIMULATION_DISTANCE) {
            WrapperPlayServerUpdateSimulationDistance packet = new WrapperPlayServerUpdateSimulationDistance(event);
            int prev = packet.getSimulationDistance();

            if (prev >= Bot.botSimulationDistance) {
                packet.setSimulationDistance(Bot.botSimulationDistance);
                if (Bot.debug)
                    Bot.logger.info("[{}] s->c [play] update_simulation_distance modified SD {}->{}", user.getName(), prev, Bot.botSimulationDistance);
            }
        }

        if (event.getPacketType() == PacketType.Play.Server.UPDATE_VIEW_DISTANCE) {
            WrapperPlayServerUpdateViewDistance packet = new WrapperPlayServerUpdateViewDistance(event);
            int prev = packet.getViewDistance();

            if (prev >= Bot.botViewDistance) {
                packet.setViewDistance(Bot.botViewDistance);
                if (Bot.debug)
                    Bot.logger.info("[{}] s->c [play] update_view_distance modified VD {}->{}", user.getName(), prev, Bot.botViewDistance);
            }
        }

        if (event.getPacketType() == PacketType.Play.Server.JOIN_GAME) {
            WrapperPlayServerJoinGame packet = new WrapperPlayServerJoinGame(event);
            int prevVD = packet.getViewDistance();
            int prevSD = packet.getSimulationDistance();

            if (prevVD >= Bot.botViewDistance) {
                packet.setViewDistance(Bot.botViewDistance);
                if (Bot.debug)
                    Bot.logger.info("[{}] s->c [play] join_game modified VD {}->{}", user.getName(), prevVD, Bot.botViewDistance);
            }
            if (prevSD >= Bot.botSimulationDistance) {
                packet.setSimulationDistance(Bot.botSimulationDistance);
                if (Bot.debug)
                    Bot.logger.info("[{}] s->c [play] join_game modified SD {}->{}", user.getName(), prevSD, Bot.botSimulationDistance);
            }
        }
    }

    @Override
    public void onPacketReceive(PacketReceiveEvent event) {
        User user = event.getUser();
        if (!Bot.playersMarkedAsBots.contains(user.getUUID())) return;

        if (event.getPacketType() == PacketType.Configuration.Client.CLIENT_SETTINGS) {
            WrapperConfigClientSettings packet = new WrapperConfigClientSettings(event);
            int prev = packet.getViewDistance();

            if (prev >= Bot.botViewDistance) {
                packet.setViewDistance(Bot.botViewDistance);
                if (Bot.debug)
                    Bot.logger.info("[{}] c->s [config] client_settings modified VD {}->{}", user.getName(), prev, Bot.botViewDistance);
            }
        }

        if (event.getPacketType() == PacketType.Play.Client.CLIENT_SETTINGS) {
            WrapperPlayClientSettings packet = new WrapperPlayClientSettings(event);
            int prev = packet.getViewDistance();

            if (prev >= Bot.botViewDistance) {
                packet.setViewDistance(Bot.botViewDistance);
                if (Bot.debug)
                    Bot.logger.info("[{}] c->s [play] client_settings modified VD {}->{}", user.getName(), prev, Bot.botViewDistance);
            }
        }
    }
}