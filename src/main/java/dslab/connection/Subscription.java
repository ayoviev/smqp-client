package dslab.connection;

import java.util.function.Consumer;

public class Subscription extends Thread {

    private final IChannel channel;
    private final Consumer<String> callback;
    private volatile boolean running = true;
    public Subscription(IChannel channel, Consumer<String> callback) {
        this.channel = channel;
        this.callback = callback;
    }

    @Override
    public void run() {
        try{
            while(running && !isInterrupted()){
                String message = channel.getFromSubscription();
                if(message == null){
                    break; //channel was closed on error
                }
                callback.accept(message);
            }

        } catch (Exception e){ }
        finally{
            running = false;
        }
    }
}

