package com.prakashone.settings;
import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController
@RequestMapping("/api/settings/business")
public class BusinessSettingsController {
 private final AppUserRepository users;
 public BusinessSettingsController(AppUserRepository users) { this.users=users; }
 public record BusinessProfile(String businessName,String ownerName,String email,String phone,String address) {}
 public record UpdateBusinessProfile(@NotBlank @Size(max=150) String businessName,@NotBlank @Size(max=120) String ownerName,@Size(max=20) String phone,@Size(max=2000) String address) {}
 @GetMapping public BusinessProfile get(Authentication auth) { return profile(currentUser(auth)); }
 @PutMapping public BusinessProfile update(@Valid @RequestBody UpdateBusinessProfile request,Authentication auth) {
  AppUser user=currentUser(auth);
  user.updateBusinessProfile(request.businessName().trim(),request.ownerName().trim(),blankToNull(request.phone()),blankToNull(request.address()));
  return profile(users.save(user));
 }
 private BusinessProfile profile(AppUser user) { return new BusinessProfile(user.getBusinessName(),user.getOwnerName(),user.getEmail(),user.getPhone(),user.getAddress()); }
 private String blankToNull(String value) { return value==null||value.isBlank()?null:value.trim(); }
 private AppUser currentUser(Authentication auth) { return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found.")); }
}