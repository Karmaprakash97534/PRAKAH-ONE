package com.prakashone.settings;
import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController
@PreAuthorize("hasAnyRole('OWNER','ADMIN')")
@RequestMapping("/api/settings/business")
public class BusinessSettingsController {
 private final AppUserRepository users;
 public BusinessSettingsController(AppUserRepository users) { this.users=users; }
 public record BusinessProfile(String businessName,String ownerName,String email,String phone,String address,String gstin) {}
 public record UpdateBusinessProfile(@NotBlank @Size(max=150) String businessName,@NotBlank @Size(max=120) String ownerName,@Size(max=20) String phone,@Size(max=2000) String address,@Size(max=15) @Pattern(regexp="(^$|[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$)") String gstin) {}
 @GetMapping public BusinessProfile get(Authentication auth) { return profile(currentUser(auth)); }
 @PutMapping public BusinessProfile update(@Valid @RequestBody UpdateBusinessProfile request,Authentication auth) {
  AppUser user=currentUser(auth);
  user.updateBusinessProfile(request.businessName().trim(),request.ownerName().trim(),blankToNull(request.phone()),blankToNull(request.address()),blankToNull(request.gstin())==null?null:request.gstin().trim().toUpperCase());
  return profile(users.save(user));
 }
 private BusinessProfile profile(AppUser user) { return new BusinessProfile(user.getBusinessName(),user.getOwnerName(),user.getEmail(),user.getPhone(),user.getAddress(),user.getGstin()); }
 private String blankToNull(String value) { return value==null||value.isBlank()?null:value.trim(); }
 private AppUser currentUser(Authentication auth) { return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found.")); }
}