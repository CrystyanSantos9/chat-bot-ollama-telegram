package dev.cryss.telegram_bot_ollama.service;

import dev.cryss.telegram_bot_ollama.mapper.UserDraftMapper;
import dev.cryss.telegram_bot_ollama.model.Category;
import dev.cryss.telegram_bot_ollama.model.CostDraft;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;


@Log4j2
@Component
@RequiredArgsConstructor
public class ChatOllamaTelegramBot extends TelegramLongPollingBot {

    private final ChatService ollama;
    private final CommandVerify commandVerify;
    private final MongoTemplate mongoTemplate;
    private final UserDraftMapper draftMapper;
    private final ConcurrentHashMap<Long, UserWindow> userWindows = new ConcurrentHashMap<> ();
    @Value("${telegram.bot.api.token}")
    private String botToken;
    @Value("${telegram.bot.max-request}")
    private Integer MAX_REQUEST_PER_MINUTE;
    private final ConcurrentHashMap<Long, State> userState = new ConcurrentHashMap<> ();
    private final ConcurrentHashMap<Long, TempCost> userDraft = new ConcurrentHashMap<> ();

    private Boolean chatValid = Boolean.TRUE;
//    List<String> cmds = Arrays.asList ("/costs","/ask","/opt","/cat");

    private static String normalizePrompt(String messsageText) {
        String prompt = messsageText.substring (4).trim ();
        return prompt;
    }

    @Override
    public void onUpdateReceived(Update update) {

        Long chatId = null;
        String messsageText = null;

        //Não temos mensagens novas, ou não temos conteúdo nelas
        if (!update.hasMessage () || !update.getMessage ().hasText ()) {
            log.info ("Mensagem não foi enviada.");
            return;
        }


        chatId = update.getMessage ().getChatId ();
        messsageText = update.getMessage ().getText ();


        if (!commandVerify.verifyIfValidCommand (messsageText) && userState.get (chatId) == null) {
            chatValid = Boolean.FALSE;
            sendText (chatId, "Digite /ask <sua_pergunta> - Para enviar uma pergunta.");
            sendText (chatId, "Digite /opt - Para listar operações disponíveis");
            return;
        }

        if (messsageText.startsWith ("/ask") && promptWasSent (messsageText, chatId)) {
            try {
                String answer = ollama.ask (normalizePrompt (messsageText));
                sendText (chatId, answer);
            } catch (Exception e) {
                log.info ("Failed to get a response from Ollama:{}", e.getMessage ());
                sendText (chatId, "Algo deu errado ao contatar LLM. Tente novamente em alguns instantes.");
                return;
            }
        }

        if (messsageText.startsWith ("/opt")) {
            sendText (chatId,
                    """
                            /ask - Fazer pergunta ao chat.
                            /costs - Inicia a entrada de uma nova despesa.
                            /cat - Lista das categorias disponíveis.
                            """);
            return;
        }

        if (messsageText.startsWith ("/cat")) {

            //aqui teria chamada ao banco
            sendText (chatId, "Categorias disponíveis");
            List<String> categories = mongoTemplate.findAll (Category.class)
                    .stream ()
                    .map (c -> c.getName ())
                    .toList ();

            sendText (chatId, "Categorias:\n" + String.join ("\n", categories));
            return;
        }


        if (messsageText.startsWith ("/costs")) {
            //O Start já foi dado, logo o proximo evento é perguntar a descricao da despesa
            //esse valor vai ser inicializado na Memoria local
            userState.put (chatId, State.ASK_DESCRIPTION);
            userDraft.put (chatId, new TempCost ());

            sendText (chatId, "1 - Descrição do custo:");
            return;
        }

        rateLimitExceeds (chatId);
        //mostra efeito de processamento enquanto a mensagem não é enviada.
        sendTypingAction (chatId);

        //máquina de estado
        //pega o estado que foi inicializado no /costs ou START
        switch (userState.getOrDefault (chatId, State.STARSTART)) {
            case ASK_DESCRIPTION:
                userDraft.get (chatId).description = messsageText;
                //joga o estado para o próximo
                userState.put (chatId, State.ASK_VALUE);
                sendText (chatId, "2 - Valor do custo:");
                break;

            case ASK_VALUE:
                //pergunta se foi parcelado
                userDraft.get (chatId).value = Double.valueOf (messsageText);
                userState.put (chatId, State.ASK_IS_INSTALLMENT);
                sendText (chatId, "3 - Parcelado? (sim/não)");
                break;

            case ASK_IS_INSTALLMENT:
                boolean isInstallment = messsageText.equalsIgnoreCase ("sim");
                //é parcelado
                userDraft.get (chatId).installment = isInstallment;

                if (isInstallment) {
                    //vai para a pergunta de quantas vezes
                    userState.put (chatId, State.ASK_INSTALLMENT_TIMES);
                    sendText (chatId, "Quantas vezes?");

                } else {
                    //se não pergunta logo pela categoria
                    userState.put (chatId, State.ASK_CATEGORY);
                    sendText (chatId, "4 - Categoria");
                }
                break;

            case ASK_INSTALLMENT_TIMES:
                //ja inicia incluindo a quantidade de parcelas
                userDraft.get (chatId).installmentTimes = Integer.valueOf (messsageText);
                userState.put (chatId, State.ASK_CATEGORY);
                sendText (chatId, "4 - Categoria:");
                break;

            case ASK_CATEGORY:
                userDraft.get (chatId).category = messsageText;
                //já entra em estado payment mode quando o usuário retornar
                userState.put (chatId, State.ASK_PAYMENT_MODE);
                sendText (chatId, "5 - Modo de pagamento:");
                break;

            //estado final
            case ASK_PAYMENT_MODE:
                userDraft.get (chatId).paymentMode = messsageText;
                userState.put (chatId, State.FINISHED);

                saveCostToMongo (chatId);
                sendText (chatId, "✔ Custo cadastrado com sucesso!");
                cleanupState (chatId);
                break;

        }


//        chatHasToStartWithAsk (messsageText, chatId);
//        chatStartsWithOpt(messsageText, chatId);
//        rateLimitExceeds (chatId);

        // remove "/ask" e todos os espaços que houverem entre a string
//        promptWasSent(messsageText, chatId);
//
//        try{
//            if(chatValid){
//                String answer = ollama.ask (normalizePrompt (messsageText));
//                sendText (chatId, answer);
//            }
//        }catch (Exception e){
//            log.info ("Failed to get a response from Ollama:{}", e.getMessage ());
//            sendText (chatId, "Algo deu errado ao contatar LLM. Tente novamente em alguns instantes.");
//            return;
//        }


    }

    private boolean promptWasSent(String messsageText, Long chatId) {
            String prompt = normalizePrompt (messsageText);
            if (prompt.isEmpty ()) {
                sendText (chatId, "Por favor, utilize o comando /ask seguido da mensagem que deseja enviar.");
                return false;
            }
        return true;
    }

    //serve para informar ao usuário que o bot está realizando um processamento
    //antes de responder
    private void sendTypingAction(long chatId) {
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

        try {
            execute (action);
        } catch (TelegramApiException e) {
            log.info ("Error sending typing action: ", e.getMessage ());
        }
    }

    private void rateLimitExceeds(Long chatId) {
        if (isRateLimited (chatId)) {
            chatValid = false;
            sendText (chatId, "Você ultrapassou o limite de mensagens. Aguarde alguns minutos e tente novamente.");
        }
    }

    private void chatHasToStartWithAsk(String update, Long chatId) {
        log.info ("method={}, " + "chatId={}, " + "message={}", "chatHasToStartWithAsk", chatId, update);
        if (!update.startsWith ("/ask")) {
            chatValid = Boolean.FALSE;
            sendText (chatId, "Digite /ask <sua_pergunta> - Para enviar uma pergunta.");
            sendText (chatId, "Digite /opt - Para listar operações disponíveis");
        }
    }

    private void chatStartsWithOpt(String update, Long chatId) {
        log.info ("method={}, " + "chatId={}, " + "message={}", "chatStartsWithOpt", chatId, update);
        if (!update.startsWith ("/opt")) {
            chatValid = Boolean.FALSE;
            sendText (chatId, "Digite /ask <sua_pergunta> - Para enviar uma pergunta.");
        }
    }

    @Override
    public String getBotUsername() {
        return "personal_finance_bot";
    }

    //ENVIA MENSAGEM DE VOLTA AO CLIENTE INFORMADO
    private void sendText(long chatId, String text) {
        SendMessage msg = SendMessage
                .builder ()
                .chatId (chatId)
                .text (text)
                .build ();

        try {
            execute (msg);
        } catch (TelegramApiException e) {
            log.info ("Error sending message={}", e.getMessage ());
        }
    }

    private boolean isRateLimited(long chatId) {
        //inicia sessao - para computar o tempo do chat
        Instant now = Instant.now ();

        userWindows.compute (chatId, (id, window) -> {
            //se a janela ainda não foi iniciado ( primeira chamada) ou
            // se já passou 1 minuto entre a última chamada e a chamada atual
            // exemplo a chamada inicial iniciou às 00:02:00
            // o now = 00:04:00
            //  Duration.between = now - start = ja se passaram 2 minutos
            if (Objects.isNull (window) || Duration.between (window.windowStart, now).toMinutes () > 1) {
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

    private void cleanupState(Long chatId) {
        userState.remove (chatId);
        userDraft.remove (chatId);
    }

    private void saveCostToMongo(Long chatId) {
        CostDraft draft = draftMapper.toCostDraft (userDraft.get (chatId));
        mongoTemplate.save (draft, "costs");
    }


    private record UserWindow(Instant windowStart, int counter) {
    }

}


