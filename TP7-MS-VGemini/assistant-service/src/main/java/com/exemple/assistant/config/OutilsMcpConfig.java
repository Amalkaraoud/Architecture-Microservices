package com.exemple.assistant.config;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.execution.ToolExecutionException;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.Arrays;

// Correctif de compatibilite Spring AI 2.0.3 : le modele Gemini lit le resultat d'un outil
// comme du JSON. Quand un outil MCP echoue (division par 0, operande hors limite), le client
// MCP leve une ToolExecutionException dont le message est du texte brut : sans ce correctif,
// la conversion echoue (HTTP 500 sur /chat) et le LLM ne voit jamais le message d'erreur.
// Ici, l'erreur est renvoyee au LLM sous forme d'un objet JSON {"erreur": "..."} : il peut
// l'expliquer a l'utilisateur, comme l'enonce l'attend (D.8, question 4).
@Configuration
public class OutilsMcpConfig {

    @Bean
    @Primary
    ToolCallbackProvider outilsMcpSecurises(@Qualifier("mcpToolCallbacks") ToolCallbackProvider mcp) {
        ToolCallback[] enveloppes = Arrays.stream(mcp.getToolCallbacks())
                .map(OutilsMcpConfig::envelopper)
                .toArray(ToolCallback[]::new);
        return ToolCallbackProvider.from(enveloppes);
    }

    private static ToolCallback envelopper(ToolCallback outil) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return outil.getToolDefinition();
            }

            @Override
            public ToolMetadata getToolMetadata() {
                return outil.getToolMetadata();
            }

            @Override
            public String call(String arguments) {
                try {
                    return outil.call(arguments);
                } catch (ToolExecutionException e) {
                    return erreurJson(e);
                }
            }

            @Override
            public String call(String arguments, ToolContext contexte) {
                try {
                    return outil.call(arguments, contexte);
                } catch (ToolExecutionException e) {
                    return erreurJson(e);
                }
            }
        };
    }

    private static String erreurJson(ToolExecutionException e) {
        String message = e.getMessage() == null ? "erreur de l'outil" : e.getMessage();
        StringBuilder sb = new StringBuilder("{\"erreur\":\"");
        for (char c : message.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c < 0x20 ? " " : String.valueOf(c));
            }
        }
        return sb.append("\"}").toString();
    }
}
