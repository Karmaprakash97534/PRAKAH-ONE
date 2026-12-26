package com.prakashone.team;

import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import com.prakashone.auth.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/team")
public class TeamController {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Set<String> ROLES = Set.of("OWNER", "ADMIN", "EMPLOYEE");
    private final AppUserRepository users;
    private final TeamInvitationRepository invitations;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public TeamController(AppUserRepository users, TeamInvitationRepository invitations,
                          PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users=users; this.invitations=invitations;
        this.passwordEncoder=passwordEncoder; this.jwtService=jwtService;
    }

    public record InviteRequest(@NotBlank @Email @Size(max=255) String email,
                                @NotBlank @Pattern(regexp="ADMIN|EMPLOYEE") String role) {}
    public record InviteResponse(Long id, String email, String role, String inviteToken, Instant expiresAt, String note) {}
    public record PendingInvite(Long id, String email, String role, Instant createdAt, Instant expiresAt) {}
    public record TeamMember(Long id, String name, String email, String role, Instant createdAt) {}
    public record AcceptRequest(@NotBlank String token, @NotBlank @Size(max=120) String ownerName,
                                @NotBlank @Size(min=8,max=72) String password) {}
    public record AcceptResponse(String accessToken, String tokenType, long expiresIn, TeamMember user) {}

    @GetMapping
    public List<TeamMember> members(Authentication auth) {
        AppUser actor=currentUser(auth);
        requireTeamManager(actor);
        return users.findAllByTenantOwnerIdOrderByCreatedAtAsc(actor.getTenantOwnerId()).stream()
            .map(u->new TeamMember(u.getId(),u.getOwnerName(),u.getEmail(),u.getRole(),u.getCreatedAt())).toList();
    }

    @GetMapping("/invitations")
    public List<PendingInvite> pending(Authentication auth) {
        AppUser actor=currentUser(auth);
        requireTeamManager(actor);
        return invitations.findAllByTenantOwnerIdAndAcceptedAtIsNullOrderByCreatedAtDesc(actor.getTenantOwnerId())
            .stream().filter(i->i.getExpiresAt().isAfter(Instant.now()))
            .map(i->new PendingInvite(i.getId(),i.getEmail(),i.getRole(),i.getCreatedAt(),i.getExpiresAt())).toList();
    }

    @PostMapping("/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public InviteResponse invite(@Valid @RequestBody InviteRequest request, Authentication auth) {
        AppUser actor=currentUser(auth);
        requireTeamManager(actor);
        String role=request.role().trim().toUpperCase(Locale.ROOT);
        if ("ADMIN".equals(actor.getRole()) && !"EMPLOYEE".equals(role))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Admins can invite employees only.");
        String email=request.email().trim().toLowerCase(Locale.ROOT);
        if(users.existsByEmailIgnoreCase(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"An account with this email already exists.");
        if(invitations.existsByTenantOwnerIdAndEmailIgnoreCaseAndAcceptedAtIsNullAndExpiresAtAfter(actor.getTenantOwnerId(),email,Instant.now()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"A valid invitation is already pending for this email.");
        byte[] bytes=new byte[32]; RANDOM.nextBytes(bytes);
        String rawToken=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expires=Instant.now().plus(48,ChronoUnit.HOURS);
        TeamInvitation saved=invitations.save(new TeamInvitation(actor.getTenantOwnerId(),actor.getId(),email,role,hash(rawToken),expires));
        return new InviteResponse(saved.getId(),email,role,rawToken,expires,
            "Share this one-time token securely. This API does not send invitation email.");
    }

    @DeleteMapping("/invitations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable Long id, Authentication auth) {
        AppUser actor=currentUser(auth);
        requireTeamManager(actor);
        TeamInvitation invitation=invitations.findByIdAndTenantOwnerIdAndAcceptedAtIsNull(id,actor.getTenantOwnerId())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Pending invitation not found."));
        invitations.delete(invitation);
    }

    @PostMapping("/accept")
    @Transactional
    public AcceptResponse accept(@Valid @RequestBody AcceptRequest request) {
        TeamInvitation invitation=invitations.findByTokenHashAndAcceptedAtIsNullForUpdate(hash(request.token()))
            .filter(i->i.getExpiresAt().isAfter(Instant.now()))
            .orElseThrow(()->new ResponseStatusException(HttpStatus.GONE,"Invitation is invalid, expired, or already used."));
        if(users.existsByEmailIgnoreCase(invitation.getEmail()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"An account with this email already exists.");
        AppUser owner=users.findById(invitation.getTenantOwnerId())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.GONE,"The business owner account is unavailable."));
        AppUser user=users.save(new AppUser(request.ownerName().trim(),owner.getBusinessName(),
            invitation.getEmail(),passwordEncoder.encode(request.password())));
        user.configureTeamAccount(invitation.getTenantOwnerId(),invitation.getRole());
        user=users.save(user);
        invitation.markAccepted();
        invitations.save(invitation);
        TeamMember member=new TeamMember(user.getId(),user.getOwnerName(),user.getEmail(),user.getRole(),user.getCreatedAt());
        return new AcceptResponse(jwtService.generateToken(user),"Bearer",jwtService.getExpirationMillis()/1000,member);
    }

    private AppUser currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found."));
    }
    private void requireTeamManager(AppUser actor) {
        if(!Set.of("OWNER","ADMIN").contains(actor.getRole()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only owners and admins can manage team access.");
    }
    private String hash(String token) {
        try {
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch(Exception ex) { throw new IllegalStateException("Unable to secure invitation token.",ex); }
    }
}
