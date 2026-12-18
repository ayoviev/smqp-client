package dslab.connection;

import dslab.connection.types.ExchangeType;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.function.Consumer;

public class Channel implements IChannel {
    private String host;
    private int port;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private boolean isConnected;
    public Channel(String host, int port) {
        this.host = host;
        this.port = port;
        this.socket = null;
        this.out = null;
        this.in = null;
        this.isConnected = false;
    }

    @Override
    public boolean connect() throws IOException {
        if(isConnected){
            return true;
        }
        try {
            socket = new Socket(host, port);
            //output stream to send data to the server
            out =
                    new PrintWriter(socket.getOutputStream(), true);
            //input stream to receive data from the server
            in =
                    new BufferedReader(
                            new InputStreamReader(socket.getInputStream())
            );
            String response = in.readLine();
            if(response != null && response.equals("ok SMQP")){
                isConnected = true;
                return true;
            } else {
                disconnect();
                return false;
            }
        } catch (IOException e){
            System.err.println("Connection failed: " + e.getMessage());
            return false;
        }
    }

    @Override
    public void disconnect() {
        try{
            out.println("exit");
            out.flush();
            socket.close();
            isConnected = false;
        } catch (IOException e){ }
        finally{
            isConnected = false;
        }
    }

    @Override
    public boolean exchangeDeclare(ExchangeType exchangeType, String exchangeName) {
        if(!isConnected) return false;
        try{
            out.println("exchange " + exchangeType.toString().toLowerCase() + " " + exchangeName );
            out.flush();
            String response = in.readLine();
            return response != null && response.startsWith("ok");
        } catch (IOException e){
            return false;
        }
    }

    @Override
    public boolean queueBind(String queueName, String bindingKey) {
        if(!isConnected) return false;
        try{
            out.println("queue " + queueName);
            //not sure about this flush()
            out.flush();
            String responseQ = in.readLine();
            if(responseQ == null || !responseQ.startsWith("ok")){
                return false;
            }
            out.println("bind " + bindingKey);
            out.flush();
            String responseB = in.readLine();
            return responseB != null && responseB.startsWith("ok");
        } catch(IOException e){
            return false;
        }
    }

    @Override
    public Thread subscribe(Consumer<String> callback) {
        if(!isConnected) return null;
        try{
            out.println("subscribe");
            out.flush();
            String response = in.readLine();
            if(response == null || !response.startsWith("ok")){
                return null;
            }
            Subscription subscription = new Subscription(this, callback);
            subscription.start();
            return subscription;
        } catch(Exception e){
            return null;
        }
    }

    @Override
    public String getFromSubscription() {
        if(!isConnected) return null;
        try{
            //blocks until line is available
            return in.readLine();
        } catch (IOException e){
            return null;
        }
    }

    @Override
    public boolean publish(String routingKey, String message) {
        if(!isConnected) return false;
        try{
            out.println("publish " + routingKey + " " + message);
            out.flush();
            String response = in.readLine();
            return response != null && response.startsWith("ok");
        } catch (IOException e){
            return false;
        }
    }
}
