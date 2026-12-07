package org.neidas.triage.repository;

import org.neidas.triage.model.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Comments. The API only uses the tenant-filtered queries; {@code findById} is for background triage. */
public interface CommentRepository extends JpaRepository<Comment, Long> {

    Page<Comment> findAllByTenantId(Long tenantId, Pageable pageable);

    Optional<Comment> findByIdAndTenantId(Long id, Long tenantId);
}
