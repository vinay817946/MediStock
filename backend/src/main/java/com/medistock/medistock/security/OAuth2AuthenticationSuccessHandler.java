package com.medistock.medistock.security;

import com.medistock.medistock.entity.*;
import com.medistock.medistock.repository.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {
    private final UserRepository users; private final RoleRepository roles; private final JwtService jwt;
    private final String frontendUrl;
    public OAuth2AuthenticationSuccessHandler(UserRepository users, RoleRepository roles, JwtService jwt,
            @Value("${medistock.frontend-url:http://localhost:3000}") String frontendUrl) {
        this.users=users; this.roles=roles; this.jwt=jwt; this.frontendUrl=frontendUrl;
    }

    @Override @Transactional
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        OAuth2User oauth=(OAuth2User)authentication.getPrincipal();
        String email=String.valueOf(oauth.getAttribute("email")).trim().toLowerCase();
        if (email.isBlank() || email.equals("null")) { response.sendRedirect(frontendUrl+"/login#oauth_error=Google%20did%20not%20provide%20an%20email"); return; }
        User user=users.findByEmail(email).orElseGet(()->create(email, String.valueOf(oauth.getAttribute("name"))));
        String token=jwt.generateToken(user.getEmail(),user.getRole().getName());
        String fragment="oauth_token="+enc(token)+"&id="+user.getId()+"&name="+enc(user.getName())+"&email="+enc(user.getEmail())+"&role="+enc(user.getRole().getName());
        response.sendRedirect(frontendUrl+"/login#"+fragment);
    }

    private User create(String email,String name){
        String roleName=users.count()==0?"ADMIN":"STAFF";
        Role role=roles.findByName(roleName).orElseThrow(()->new IllegalStateException("Role not initialized"));
        return users.save(User.builder().email(email).name(name==null||name.equals("null")?email:name)
                .password("OAUTH2_LOGIN_ONLY").role(role).build());
    }
    private String enc(String value){return URLEncoder.encode(value, StandardCharsets.UTF_8);}
}
