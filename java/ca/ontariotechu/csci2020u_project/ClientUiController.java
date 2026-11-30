/**
 * @author Ginthushan Kandasamy
 * @author Kaathihan Luxmachandran 
 * @author Wenbo Zhang
 * @author Michael DeMelo 
 * @version 1.0
 * @since 1.0
 */

package ca.ontariotechu.csci2020u_project;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import java.util.Scanner;

public class ClientUiController implements Initializable {
    @FXML
    private TextArea txtArea;
    @FXML
    private TextField chatMessage;
    @FXML
    private Label label;
    @FXML
    private TextField privateMessageField;

    private BufferedReader bufferedReader;
    private PrintWriter printWriter;
    private Socket socket;

    public void write(String line){
        // Socket threads must hand UI updates to the JavaFX thread
        if (Platform.isFxApplicationThread()) {
            txtArea.appendText(line + "\n");
        } else {
            Platform.runLater(() -> txtArea.appendText(line + "\n"));
        }
    }

    /**
     * When user clicking the exit button,
     * this function will send a message to server, this message represents the user want to exit
     */
    @FXML
    private void handleExit(){
        if (printWriter != null) printWriter.println(Protocol.EXIT);
        System.exit(0);
    }

    /**
     * This function is used to send messages to sever
     * If the user want to send private message, the format of the message sent to the server is:
     * @ username:private messages
     */
    @FXML
    private void sendMessages(){
        String privateMessage = privateMessageField.getText();
        String message = chatMessage.getText();

        if (printWriter == null) {
            write("Not connected.");
            return;
        }
        if (message != null && !message.isBlank()){
            if (!privateMessage.equals("")){
                printWriter.println("@" + privateMessage + ":" + message);
                write("private message to " + privateMessage + " : " + message);
            }else {
                printWriter.println(message);
            }
        }

        chatMessage.clear();
//        System.out.println(privateMessage);

    }


    /**
     * This function will be used to receive message from the server, then append it to textArea
     */
    public void receiveMessages(){
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String msg;
                    while ((msg = bufferedReader.readLine()) != null) {
                        write(msg);
                    }
                    write("Disconnected from server.");
                } catch (IOException e) {
                    write("Connection lost: " + e.getMessage());
                }
            }
        }).start();
    }

    /**
     * This function will be called when the client interface starts.
     * It will receive the username, server address and port from Start_Controller
     * Then communicate with the server
     * @param location
     * @param resources
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        txtArea.setEditable(false);
        label.setText("Welcome " + Start_Controller.username);

        String ipAddress = Start_Controller.ip;
        int port = Integer.parseInt(Start_Controller.port);
        try {
            socket = TlsConfig.clientSocket(ipAddress, port);
            bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            printWriter = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            printWriter.println(Start_Controller.username);
            this.write("Connected to " + ipAddress + ":" + port + " over TLS 1.3");

            receiveMessages();
        }catch (Exception e){
            this.write("Could not connect securely: " + e.getMessage());
        }

    }

    /**
     * This function is used to save a chat log to a .txt file if the user desires
     */
    @FXML
    void saveChatLog(ActionEvent event){
        FileChooser fileChooser = new FileChooser();
        fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("Add All", "*"));
        fileChooser.setTitle("Save your file");
        File file = fileChooser.showSaveDialog(new Stage());

        //Gets time when chat log was saved
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
        LocalDateTime now = LocalDateTime.now();

        if (fileChooser != null){
            try {
                PrintStream prinS = new PrintStream(file);
                prinS.println("Chat log saved on : " + dtf.format(now) + "\n");
                prinS.println(txtArea.getText());

            }
            catch (Exception E){
                System.out.println("Failed to save chat");
            }
        }
    }
}