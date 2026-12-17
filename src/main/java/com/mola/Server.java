package com.mola;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {
    private final static int PORT = 3000; 
    public static void main(String[] args) {
        try(ServerSocket server = new ServerSocket(PORT);){
            while(true){
                Socket clientSocket = server.accept();
                ClientHandler ch = new ClientHandler(clientSocket);
                
                //runnare un thread alla volta; 
                ch.run(); 
                
            }

        }catch (IOException e) {
            System.out.println("Errore server: " + e.getMessage());
        }
    }
}   