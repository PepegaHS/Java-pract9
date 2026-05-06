import java.io.FileWriter;
import java.io.IOException;

public class Logger {
    public static synchronized void log(String msg){
        try{
            FileWriter logger = new FileWriter("msglog.log",true);
            logger.write(msg);
            logger.write("\n");
            logger.close();

        }
        catch (IOException e) {
            e.printStackTrace();
        }
    }
}
