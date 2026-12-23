package com.audionovelashero.api.catalog.service;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.catalog.domain.Author;
import com.audionovelashero.api.catalog.domain.AuthorFollow;
import com.audionovelashero.api.catalog.dto.AuthorFollowResponse;
import com.audionovelashero.api.catalog.dto.AuthorResponse;
import com.audionovelashero.api.catalog.dto.CreateAuthorRequest;
import com.audionovelashero.api.catalog.repository.AuthorFollowRepository;
import com.audionovelashero.api.catalog.repository.AuthorRepository;
import com.audionovelashero.api.common.dto.PagedResponse;
import com.audionovelashero.api.common.dto.PaginationUtils;
import com.audionovelashero.api.common.exception.BusinessRuleException;
import com.audionovelashero.api.common.exception.ResourceNotFoundException;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthorService {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");
    private static final int MAX_SLUG_BASE_LENGTH = 140;

    private final AuthorRepository authorRepository;
    private final AuthorFollowRepository authorFollowRepository;
    private final UserRepository userRepository;

    public AuthorService(
            AuthorRepository authorRepository,
            AuthorFollowRepository authorFollowRepository,
            UserRepository userRepository
    ) {
        this.authorRepository = authorRepository;
        this.authorFollowRepository = authorFollowRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AuthorResponse createAuthor(CreateAuthorRequest request) {
        String trimmedName = request.name().trim();
        Author author = new Author();
        author.setName(trimmedName);
        author.setSlug(generateUniqueSlug(trimmedName));
        author.setBio(trimToNull(request.bio()));
        author.setLocation(trimToNull(request.location()));
        author.setFollowersCount(0);

        Author saved = authorRepository.save(author);
        return AuthorResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuthorResponse> listAuthors(int page, int pageSize) {
        Pageable pageable = PaginationUtils.toPageable(page, pageSize, Sort.by(Sort.Direction.ASC, "name"));
        Page<AuthorResponse> authorPage = authorRepository.findAll(pageable).map(AuthorResponse::from);
        return PagedResponse.from(authorPage);
    }

    @Transactional
    public AuthorFollowResponse followAuthor(UUID authorId, AuthenticatedUser principal) {
        Author author = authorRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("Autor", authorId));

        if (!authorFollowRepository.existsByUserIdAndAuthorId(principal.userId(), authorId)) {
            User user = userRepository.findById(principal.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("Usuario", principal.userId()));

            AuthorFollow follow = new AuthorFollow();
            follow.setUser(user);
            follow.setAuthor(author);
            authorFollowRepository.save(follow);

            author.setFollowersCount(author.getFollowersCount() + 1);
            authorRepository.save(author);
        }

        return new AuthorFollowResponse(author.getId(), true, author.getFollowersCount());
    }

    @Transactional
    public AuthorFollowResponse unfollowAuthor(UUID authorId, AuthenticatedUser principal) {
        Author author = authorRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("Autor", authorId));

        Optional<AuthorFollow> existingFollow =
                authorFollowRepository.findByUserIdAndAuthorId(principal.userId(), authorId);
        if (existingFollow.isPresent()) {
            authorFollowRepository.delete(existingFollow.get());
            author.setFollowersCount(Math.max(0, author.getFollowersCount() - 1));
            authorRepository.save(author);
        }

        return new AuthorFollowResponse(author.getId(), false, author.getFollowersCount());
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuthorResponse> listFollowedAuthors(
            AuthenticatedUser principal,
            int page,
            int pageSize
    ) {
        Pageable pageable = PaginationUtils.toPageable(page, pageSize, Sort.unsorted());
        Page<AuthorResponse> followedPage = authorFollowRepository
                .findByUserIdOrderByCreatedAtDesc(principal.userId(), pageable)
                .map(follow -> AuthorResponse.from(follow.getAuthor()));
        return PagedResponse.from(followedPage);
    }

    @Transactional
    public Author resolveOrCreateAuthor(
            UUID authorId,
            String authorName,
            String authorBio,
            String authorLocation
    ) {
        if (authorId != null) {
            return authorRepository.findById(authorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Autor", authorId));
        }

        if (authorName == null || authorName.isBlank()) {
            throw new BusinessRuleException("Debe indicar un 'authorId' existente o un 'authorName' válido.");
        }

        String trimmedName = authorName.trim();
        return authorRepository.findByNameIgnoreCase(trimmedName)
                .orElseGet(() -> {
                    Author newAuthor = new Author();
                    newAuthor.setName(trimmedName);
                    newAuthor.setSlug(generateUniqueSlug(trimmedName));
                    newAuthor.setBio(trimToNull(authorBio));
                    newAuthor.setLocation(trimToNull(authorLocation));
                    newAuthor.setFollowersCount(0);
                    return authorRepository.save(newAuthor);
                });
    }

    private String generateUniqueSlug(String input) {
        String base = slugify(input);
        String candidate = base;
        while (authorRepository.existsBySlug(candidate)) {
            String suffix = UUID.randomUUID().toString().substring(0, 6);
            candidate = base + "-" + suffix;
        }
        return candidate;
    }

    private String slugify(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        String ascii = COMBINING_MARKS.matcher(normalized).replaceAll("");
        String slug = NON_ALPHANUMERIC.matcher(ascii.toLowerCase(Locale.ROOT))
                .replaceAll("-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            slug = "autor";
        }
        if (slug.length() > MAX_SLUG_BASE_LENGTH) {
            slug = slug.substring(0, MAX_SLUG_BASE_LENGTH).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "autor" : slug;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
