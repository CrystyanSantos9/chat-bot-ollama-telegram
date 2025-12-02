package dev.cryss.telegram_bot_ollama.service;

import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;

@Component
@Log4j2
public class CommandVerifyImpl implements CommandVerify{
    @Override
    public Boolean verifyIfValidCommand(String cmd) {

        log.info ("method={}" + "command={}", "verifyIfValidCommand", cmd);

        if(cmd.contains ("/costs")){
            return true;
        }

        if(cmd.contains ("/ask")){
            return true;
        }

        if(cmd.contains ("/opt")){
            return true;
        }

        return cmd.contains ("/cat");

    }


}
