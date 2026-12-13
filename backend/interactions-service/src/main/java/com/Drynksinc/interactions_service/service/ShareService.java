package com.Drynksinc.interactions_service.service;

import com.Drynksinc.interactions_service.dto.ShareRequest;
import com.Drynksinc.interactions_service.dto.ShareResponse;
import com.Drynksinc.interactions_service.model.Share;
import com.Drynksinc.interactions_service.repository.ShareRepository;
import com.Drynksinc.interactions_service.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ShareService {

    private final ShareRepository shareRepository;

    public ShareService(ShareRepository shareRepository) {
        this.shareRepository = shareRepository;
    }

    public ShareResponse share(ShareRequest request, AuthUser user) {
        if (request.toUserId().equals(user.id())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não podes partilhar contigo próprio");
        }

        Share share = new Share();
        share.setFromUserId(user.id());
        share.setToUserId(request.toUserId());
        share.setDrinkId(request.drinkId());
        share.setMessage(request.message());

        Share saved = shareRepository.save(share);
        return toResponse(saved);
    }

    public List<ShareResponse> getInbox(AuthUser user) {
        return shareRepository.findByToUserIdOrderByCreatedAtDesc(user.id())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private ShareResponse toResponse(Share s) {
        return new ShareResponse(
                s.getId(),
                s.getFromUserId(),
                s.getToUserId(),
                s.getDrinkId(),
                s.getMessage(),
                s.isRead(),
                s.getCreatedAt()
        );
    }
}