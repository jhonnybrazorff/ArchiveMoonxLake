package com.mola;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {

    Socket socket;

    public ClientHandler(Socket socket){
        this.socket = socket;
    }

    @Override
    public void run() {
        try(BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        ){
            String req = in.readLine(); 
            while(req != null){
                String[] parti = req.trim().split(" ");
                //cartella dove sono presenti i file .txt
                File cartella = new File("documenti");
                File file = new File(cartella, parti); 
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        gestisciRichiesta();
    }

    private void gestisciRichiesta() {
        
    }

}
