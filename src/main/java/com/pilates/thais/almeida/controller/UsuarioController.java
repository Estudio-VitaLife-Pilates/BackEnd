package com.pilates.thais.almeida.controller;

import com.pilates.thais.almeida.dto.usuario.*;
import com.pilates.thais.almeida.entity.Usuario;
import com.pilates.thais.almeida.mapper.UsuarioMapper;
import com.pilates.thais.almeida.service.UsuarioService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

@RestController
@Tag(name = "Usuários", description = "Autenticação e usuários")
@RequestMapping("/usuarios")
public class UsuarioController {
    public static final String COOKIE_NOME = "authToken";

    @Value("${jwt.validity}")
    private long jwtValidity;

    @Value("${cookie.secure}")
    private boolean cookieSecure;

    private UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping
    @SecurityRequirement(name = "Bearer")
    public ResponseEntity<Void> criar(
            @RequestBody @Valid UsuarioCriacaoDto usuarioCriacaoDto
    ){
        Usuario novoUsuario = UsuarioMapper.toEntity(usuarioCriacaoDto);
        usuarioService.criar(novoUsuario);
        return ResponseEntity.status(org.springframework.http.HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public ResponseEntity<UsuarioSessaoDto> login(
            @RequestBody UsuarioLoginDto usuarioLoginDto,
            HttpServletResponse response
    ){
        Usuario usuario = UsuarioMapper.toEntity(usuarioLoginDto);

        UsuarioTokenDto autenticado = usuarioService.autenticar(usuario);

        ResponseCookie cookie = ResponseCookie.from(COOKIE_NOME, autenticado.getToken())
                .httpOnly(true)                          // inacessível ao JavaScript
                .secure(cookieSecure)                    // true em produção, via COOKIE_SECURE (exige HTTPS)
                .sameSite("Strict")                      // bloqueia envio cross-site (mitiga CSRF)
                .path("/")                               // valido para toda a aplicacao
                .maxAge(Duration.ofSeconds(jwtValidity)) // expira junto com o token JWT
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        UsuarioSessaoDto sessao = UsuarioMapper.toSessao(autenticado);
        return ResponseEntity.ok(sessao);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        usuarioService.logout();

        ResponseCookie cookie = ResponseCookie.from(COOKIE_NOME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Strict")
                .path("/")
                .maxAge(0)  // maxAge=0 instrui o browser a deletar o cookie imediatamente
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "Bearer")
    public ResponseEntity<UsuarioListarDto> meuPerfil(@AuthenticationPrincipal UsuarioDetalhesDto usuarioLogado) {
        UsuarioListarDto perfil = new UsuarioListarDto();
        perfil.setId(usuarioLogado.getId());
        perfil.setNome(usuarioLogado.getNome());
        perfil.setEmail(usuarioLogado.getUsername());
        return ResponseEntity.ok(perfil);
    }

    @GetMapping
    @SecurityRequirement(name = "Bearer")
    public ResponseEntity<List<UsuarioListarDto>> listarTodos() {
        List<UsuarioListarDto> usuariosEncontrados = this.usuarioService.listarTodos();

        if (usuariosEncontrados.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(usuariosEncontrados);
    }
}
