package dev.cryss.telegram_bot_ollama.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;


@Log4j2
@Component
@RequiredArgsConstructor
public class ChatOllamaTelegramBot extends TelegramLongPollingBot {

    @Value("${telegram.bot.api.token}")
    private String botToken;

    @Value("${telegram.bot.max-request}")
    private Integer MAX_REQUEST_PER_MINUTE;

    private final ChatService ollama;

    private final ConcurrentHashMap<Long, UserWindow> userWindows = new ConcurrentHashMap<> ();

    private Boolean chatValid = Boolean.TRUE;

    @Override
    public void onUpdateReceived(Update update) {

        Long chatId = null;
        String messsageText = null;

        //Não temos mensagens novas, ou não temos conteúdo nelas
        if(!update.hasMessage () || !update.getMessage ().hasText ()){
            log.info ("Mensagem não foi enviada.");
            return;
        }

        chatId = update.getMessage ().getChatId ();
        messsageText = update.getMessage ().getText ();

        chatHasToStartWithAsk (messsageText, chatId);
        chatStartsWithOpt(messsageText, chatId);
        rateLimitExceeds (chatId);

        // remove "/ask" e todos os espaços que houverem entre a string
        promptWasSent(messsageText, chatId);

        //mostra efeito de processamento enquanto a mensagem não é enviada.
        sendTypingAction (chatId);

        try{
            if(chatValid){
                String answer = ollama.ask (normalizePrompt (messsageText));
                sendText (chatId, answer);
            }
        }catch (Exception e){
            log.info ("Failed to get a response from Ollama:{}", e.getMessage ());
            sendText (chatId, "Algo deu errado ao contatar LLM. Tente novamente em alguns instantes.");
            return;
        }


    }

    private void promptWasSent(String messsageText, Long chatId) {
        if(chatValid) {
            String prompt = normalizePrompt (messsageText);
            if (prompt.isEmpty ()) {
                chatValid = false;
                sendText (chatId, "Por favor, utilize o comando /ask seguido da mensagem que deseja enviar.");
            }
        }
    }


    private static String normalizePrompt(String messsageText) {
        String prompt = messsageText.substring (4).trim ();
        return prompt;
    }

    //serve para informar ao usuário que o bot está realizando um processamento
    //antes de responder
    private void sendTypingAction(long chatId){
        SendChatAction action = new SendChatAction ();
        action.setChatId (chatId);

        action.setAction (ActionType.TYPING);

            //        Principais ações possíveis
            //
            //TYPING
            //
            //UPLOAD_PHOTO
            //
            //UPLOAD_VIDEO
            //
            //RECORD_AUDIO
            //
            //FIND_LOCATION
            //
            //etc.

        try{
            execute (action);
        }catch (TelegramApiException e){
            log.info ("Error sending typing action: ", e.getMessage ());
        }
    }

    private void rateLimitExceeds(Long chatId) {
        if(isRateLimited (chatId)){
            chatValid = false;
            sendText (chatId, "Você ultrapassou o limite de mensagens. Aguarde alguns minutos e tente novamente.");
        }
    }

    private void chatHasToStartWithAsk(String update, Long chatId) {
        log.info ("method={}, "+ "chatId={}, " + "message={}"  , "chatHasToStartWithAsk", chatId, update);
        if(!update.startsWith ("/ask")){
            chatValid = Boolean.FALSE;
            sendText (chatId, "Digite /ask <sua_pergunta> - Para enviar uma pergunta.");
            sendText (chatId, "Digite /opt - Para listar operações disponíveis");
        }
    }

    private void chatStartsWithOpt(String update, Long chatId) {
        log.info ("method={}, "+ "chatId={}, " + "message={}"  , "chatStartsWithOpt", chatId, update);
        if(!update.startsWith ("/opt")){
            chatValid = Boolean.FALSE;
            sendText (chatId, "Digite /ask <sua_pergunta> - Para enviar uma pergunta.");
        }
    }

    @Override
    public String getBotUsername() {
        return "personal_finance_bot";
    }

    //ENVIA MENSAGEM DE VOLTA AO CLIENTE INFORMADO
    private void sendText(long chatId, String text){
        SendMessage msg = SendMessage
                .builder()
                .chatId (chatId)
                .text (text)
                .build();

        try{
            execute (msg);
        }catch (TelegramApiException e){
            log.info ("Error sending message={}",e.getMessage ());
        }
    }

    private boolean isRateLimited(long chatId){
        //inicia sessao - para computar o tempo do chat
        Instant now = Instant.now ();

        userWindows.compute (chatId, (id, window)->{
            //se a janela ainda não foi iniciado ( primeira chamada) ou
            // se já passou 1 minuto entre a última chamada e a chamada atual
            // exemplo a chamada inicial iniciou às 00:02:00
            // o now = 00:04:00
            //  Duration.between = now - start = ja se passaram 2 minutos
            if(Objects.isNull (window) || Duration.between (window.windowStart, now).toMinutes ()>1){
                //inicializa o contador
                return new UserWindow (now, 1);
            }
            //janela ainda dentro do tempo, então aumenta o contador para limitar o número de mensagens
            return new UserWindow (window.windowStart, window.counter () + 1);
        });

        return userWindows.get (chatId).counter >= MAX_REQUEST_PER_MINUTE;
    }

    @Override
    public String getBotToken() {
        return this.botToken;
    }

    private record UserWindow(Instant windowStart, int counter){};

}


