package dslab.cli;

import dslab.client.IClient;
import dslab.config.Config;
import dslab.connection.Channel;
import dslab.connection.types.ExchangeType;

import java.io.*;
import java.util.Locale;

public class ClientCLI implements IClientCLI {
    private final IClient client;
    private final Config config;
    private final BufferedReader reader;
    private final PrintStream writer;
    private final String componentId;
    private Channel channel;

    public ClientCLI(IClient client, Config config, InputStream in, OutputStream out) {
        this.client = client;
        this.config = config;
        this.reader =
                new BufferedReader(
                        new InputStreamReader(in)
                );
        this.writer =
                new PrintStream(out, true);
        this.componentId = config.getBaseName();

    }

    @Override
    public void run() {
        try {
            while (true) {
                printPrompt();
                String input = reader.readLine();
                if (input == null) break; // EOF
                input = input.trim();
                if (input.isEmpty()) continue;

                String[] parts = input.split("\\s+");
                String command = parts[0].toLowerCase(Locale.ROOT);

                switch (command) {
                    case "channel":
                        if (parts.length != 2) {
                            writer.println("error");
                            break;
                        }
                        String broker = parts[1];
                        Channel newChannel = createChannel(broker);
                        if (newChannel == null || !newChannel.connect()) {
                            writer.println("error");
                        } else {
                            if (channel != null) channel.disconnect();
                            channel = newChannel;
                            writer.println("ok");
                        }
                        break;

                    case "subscribe":
                        if (parts.length != 5) {
                            writer.println("error");
                            break;
                        }
                        if (channel == null) {
                            writer.println("error");
                            break;
                        }
                        try {
                            String exchangeName = parts[1];
                            ExchangeType type = ExchangeType.valueOf(parts[2].toUpperCase());
                            String queueName = parts[3];
                            String bindingKey = parts[4];

                            boolean exOk = channel.exchangeDeclare(type, exchangeName);
                            boolean qbOk = channel.queueBind(queueName, bindingKey);
                            if (!exOk || !qbOk) {
                                writer.println("error");
                                break;
                            }

                            Thread subThread = channel.subscribe(writer::println);
                            if (subThread == null) {
                                writer.println("error");
                                break;
                            }

                            writer.println("ok");
                            // Wait for user input to stop subscription
                            reader.readLine();
                            subThread.interrupt();
                            channel.disconnect();
                        } catch (Exception e) {
                            writer.println("error");
                        }
                        break;

                    case "publish":
                        if (parts.length != 5) {
                            writer.println("error");
                            break;
                        }
                        if (channel == null) {
                            writer.println("error");
                            break;
                        }
                        try {
                            String exchangeName = parts[1];
                            ExchangeType type = ExchangeType.valueOf(parts[2].toUpperCase());
                            String routingKey = parts[3];
                            String message = parts[4];

                            boolean exOk = channel.exchangeDeclare(type, exchangeName);
                            boolean pubOk = channel.publish(routingKey, message);
                            writer.println(exOk && pubOk ? "ok" : "error");
                        } catch (Exception e) {
                            writer.println("error");
                        }
                        break;

                    case "shutdown":
                        if (channel != null) {
                            channel.disconnect();
                        }
                        writer.println("ok");
                        return;

                    default:
                        writer.println("error");
                }
            }
        }catch (IOException e){
            writer.println("error");
        }
    }

    @Override
    public void printPrompt() {
        writer.print(componentId + "> ");
        writer.flush();
    }

    /**
     * A channel is an instance which is used to multiplex connections on a single TCP connection.
     * Please read the documentation of the {@link Channel} class for more information.
     * Attention should be paid if the channel is already connected to a broker, it should be disconnected first.
     *
     * @param broker the broker to which the channel should be created
     * @return the channel to which a connection is established with the specified broker
     */
    private Channel createChannel(String broker) {
        try{
            String hostKey = broker + ".host";
            String portKey = broker + ".port";
            if(!config.containsKey(hostKey) || !config.containsKey(portKey)){
                return null;
            }
            String host = config.getString(hostKey);
            int port = config.getInt(portKey);
            return new Channel(host, port);
        } catch (Exception e){
            return null;
        }
    }
}
