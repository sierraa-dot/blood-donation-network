package tn.bdn.security;

import java.security.Principal;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import tn.bdn.repository.UserAccountRepository;

@Component
public class JwtStompInterceptor implements ChannelInterceptor {
    private final JwtService jwtService;
    private final UserAccountRepository userRepository;

    public JwtStompInterceptor(JwtService jwtService, UserAccountRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authorization = accessor.getFirstNativeHeader("Authorization");
            if (authorization == null || !authorization.startsWith("Bearer ")) {
                throw new AccessDeniedException("A bearer token is required for WebSocket connections");
            }
            String token = authorization.substring(7);
            if (!jwtService.isValid(token)) {
                throw new AccessDeniedException("Invalid WebSocket token");
            }
            String email = jwtService.extractEmail(token);
            if (userRepository.findByEmail(email).isEmpty()) {
                throw new AccessDeniedException("WebSocket user no longer exists");
            }
            accessor.setUser((Principal) () -> email);
        }
        return message;
    }
}
