package com.exemple.assistant.agent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

// Ajout de ce compte rendu (hors enonce) : Spring AI 2.0.3 ne journalise pas, meme en DEBUG, la
// definition des outils jointe a la requete Gemini (nom, description, schema JSON des parametres).
// Cet advisor l'ecrit sous la categorie org.springframework.ai, donc activee par la meme
// propriete logging.level.org.springframework.ai=DEBUG (etape E.1), sans aucune cle ni secret.
public class JournalOutilsAdvisor implements CallAdvisor {

    private static final Logger LOG = LoggerFactory.getLogger("org.springframework.ai.outils.JournalOutils");

    private final ToolCallbackProvider outils;

    public JournalOutilsAdvisor(ToolCallbackProvider outils) {
        this.outils = outils;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        if (LOG.isDebugEnabled()) {
            ToolCallback[] callbacks = outils.getToolCallbacks();
            LOG.debug("definition des outils jointe a la requete : {} outils", callbacks.length);
            for (ToolCallback cb : callbacks) {
                LOG.debug("outil {} : {} | schema {}", cb.getToolDefinition().name(),
                        cb.getToolDefinition().description(), cb.getToolDefinition().inputSchema());
            }
        }
        return chain.nextCall(request);
    }

    @Override
    public String getName() {
        return "JournalOutilsAdvisor";
    }

    @Override
    public int getOrder() {
        return 1000;
    }
}
