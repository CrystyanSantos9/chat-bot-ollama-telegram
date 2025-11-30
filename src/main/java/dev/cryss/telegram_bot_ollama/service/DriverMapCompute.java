package dev.cryss.telegram_bot_ollama.service;

import lombok.extern.log4j.Log4j2;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;

@Log4j2
public class DriverMapCompute {

   static ConcurrentHashMap<String, JanelaDeUso> janelaDeUso = new ConcurrentHashMap<String, JanelaDeUso> ();

    private static boolean isRateLimited(String chatId){
        //inicia sessao - para computar o tempo do chat
        Instant now = Instant.now ();

        janelaDeUso.compute (chatId, (id, janela)->{
            //se a janela ainda não foi iniciado ( primeira chamada) ou
            // se já passou 1 minuto entre a última chamada e a chamada atual

log.info ("O ID É={}", id);
            log.info ("A janela é ={}", janela);

            log.info ("Tempo inicial - tempo atual = {}", Duration.between (janela.iniciadoEm, now).toMinutes ());
            log.info ("Já se passou mais de um minuto entre a janela inicial e agora?={}",Duration.between (janela.iniciadoEm, now).toMinutes () > 1);

            if(janela == null || Duration.between (janela.iniciadoEm, now).toMinutes () > 1){
                //cria uma nova janela de tempo
                return new JanelaDeUso (now, 1);
            }
            //caso a janela já exista e não tenha excedido o tempo entre uma conversa e outra, soma um no contador
            //e cria uma nova janela com o tempo restante da ultima janela
            return new JanelaDeUso (janela.iniciadoEm, janela.contado + 1);
        });

        log.info ("Janela de uso nova?={}",janelaDeUso.get (chatId).contado);
        //verifica se já passou o limite de mensagens
        return janelaDeUso.get (chatId).contado > 5;
    }


    public static void main(String[] args) {


        var chatId = "ABC";
        var janelaInicial = new JanelaDeUso (Instant.now ().minus (Duration.of (2, ChronoUnit.MINUTES)), 1);
        janelaDeUso.put (chatId, janelaInicial);


        var passouDoLimite = isRateLimited ("ABC");

        log.info ("Passou do limite o contado?={}", passouDoLimite);


        String ask = "/ASK";

        System.out.println ("Todo o '/ask' removido = " + ask.substring (4).trim ());




    }




    private record JanelaDeUso(Instant iniciadoEm, int contado){};
}
