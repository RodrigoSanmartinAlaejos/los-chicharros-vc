package com.loschicharros.api.me;

import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.UnauthorizedException;
import com.loschicharros.api.me.dto.MeResponse;
import com.loschicharros.api.me.dto.MeUpdateRequest;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** La cuenta de la sesión y los datos de su persona (H29, «Mi perfil»). */
@Service
@Transactional(readOnly = true)
public class MeService {

  private final UserRepository users;

  MeService(UserRepository users) {
    this.users = users;
  }

  /**
   * Mi cuenta, mis roles y mi persona.
   *
   * @param userId cuenta de la sesión
   * @return la cuenta
   * @throws UnauthorizedException si la cuenta ya no existe o no puede entrar
   */
  public MeResponse get(long userId) {
    return MeResponse.from(account(userId));
  }

  /**
   * Cambia el teléfono y el consentimiento de imagen de mi persona.
   *
   * @param userId cuenta de la sesión
   * @param request teléfono y consentimiento
   * @return la cuenta con los datos nuevos
   * @throws UnauthorizedException si la cuenta ya no existe o no puede entrar
   * @throws InvalidFieldException si la cuenta no tiene persona (el administrador inicial)
   */
  @Transactional
  public MeResponse update(long userId, MeUpdateRequest request) {
    var user = account(userId);
    if (user.getPerson() == null) {
      throw new InvalidFieldException(
          "phone", "Tu cuenta no tiene datos personales: es la del administrador inicial");
    }
    user.getPerson().changeContact(request.phone(), request.imageConsent());
    users.flush();
    return MeResponse.from(user);
  }

  private User account(long userId) {
    return users
        .findById(userId)
        .filter(User::canLogIn)
        .orElseThrow(() -> new UnauthorizedException("Tu sesión ya no es válida"));
  }
}
