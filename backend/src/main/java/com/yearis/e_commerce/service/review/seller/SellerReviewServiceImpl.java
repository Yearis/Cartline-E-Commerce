package com.yearis.e_commerce.service.review.seller;

import com.yearis.e_commerce.entity.Seller;
import com.yearis.e_commerce.entity.SellerReview;
import com.yearis.e_commerce.entity.User;
import com.yearis.e_commerce.exception.ActionNotAllowedException;
import com.yearis.e_commerce.exception.ResourceAlreadyExistsException;
import com.yearis.e_commerce.exception.ReviewNotFoundException;
import com.yearis.e_commerce.exception.SellerNotFoundException;
import com.yearis.e_commerce.mapper.ReviewMapper;
import com.yearis.e_commerce.security.Utils;
import com.yearis.e_commerce.payload.review.seller.SellerReviewRequest;
import com.yearis.e_commerce.payload.review.seller.SellerReviewResponse;
import com.yearis.e_commerce.repository.review.seller.SellerReviewRepository;
import com.yearis.e_commerce.repository.seller.SellerRepository;
import com.yearis.e_commerce.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerReviewServiceImpl implements SellerReviewService {

    private final UserRepository userRepository;
    private final SellerRepository sellerRepository;
    private final SellerReviewRepository sellerReviewRepository;
    private final ReviewMapper reviewMapper;
    private final Utils utils;

    @Override
    @Transactional
    public SellerReviewResponse reviewSeller(Long sellerId, SellerReviewRequest reviewRequest) {

        User currentUser = utils.currentUser();

        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new SellerNotFoundException("Seller not found"));

        // we check if user has already reviewed seller or not
        if (sellerReviewRepository.existsByUserIdAndSellerId(currentUser.getId(), sellerId)) {
            throw new ResourceAlreadyExistsException("Review already exists");
        }

        // add user and seller to review
        SellerReview review = reviewMapper.toSellerReviewEntity(reviewRequest);
        review.setUser(currentUser);
        review.setSeller(seller);

        // add review in current user's
        currentUser.getSellerReviews().add(review);

        // add review in seller
        seller.getReviews().add(review);
        seller.calculateAverageRating();

        SellerReview savedReview = sellerReviewRepository.save(review);

        userRepository.save(currentUser);
        sellerRepository.save(seller);

        return reviewMapper.toSellerReviewResponse(savedReview);
    }

    @Override
    public SellerReviewResponse getSellerReview(Long reviewId, Long sellerId) {

        SellerReview review = sellerReviewRepository.findByIdAndSellerId(reviewId, sellerId)
                .orElseThrow(() -> new ReviewNotFoundException("Review not found"));

        return reviewMapper.toSellerReviewResponse(review);
    }

    @Override
    public List<SellerReviewResponse> getSellerReviews(Long sellerId, int pageNo, int pageSize) {

        Sort sort = Sort.by("overallRating").descending();

        Pageable pageable = PageRequest.of(pageNo, pageSize, sort);

        Page<SellerReview> reviewPage = sellerReviewRepository.findBySellerId(sellerId, pageable);

        return reviewPage.getContent().stream()
                .map(reviewMapper::toSellerReviewResponse)
                .toList();
    }

    @Override
    @Transactional
    public SellerReviewResponse updateSellerReview(Long sellerId, Long reviewId, SellerReviewRequest reviewRequest) {

        User currentUser = utils.currentUser();

        // we check if user has already reviewed seller or not
        SellerReview review = sellerReviewRepository.findById(reviewId)
                .orElseThrow(() -> new ReviewNotFoundException("Review doesn't exist"));

        if (!review.getUser().getId().equals(currentUser.getId()) ||
                !review.getSeller().getId().equals(sellerId)) {
            throw new ActionNotAllowedException("You are not authorized to update this review");
        }

       // now we check what field user has sent to update

        // if its service rating
        if (reviewRequest.getServiceRating() != null) {

            // if service rating is not equal to its previous rating we update
            if (!reviewRequest.getServiceRating().equals(review.getServiceRating())) {
                review.setServiceRating(reviewRequest.getServiceRating());
            }
        }

        // if its delivery rating
        if (reviewRequest.getDeliveryRating() != null) {

            // if delivery rating is not equal to its previous rating we update
            if (!reviewRequest.getDeliveryRating().equals(review.getDeliveryRating())) {
                review.setDeliveryRating(reviewRequest.getDeliveryRating());
            }
        }

        // if its packaging rating
        if (reviewRequest.getPackagingRating() != null) {

            // if packaging rating is not equal to its previous rating we update
            if (!reviewRequest.getPackagingRating().equals(review.getPackagingRating())) {
                review.setPackagingRating(reviewRequest.getPackagingRating());
            }
        }

        // if its product accuracy rating
        if (reviewRequest.getProductAccuracyRating() != null) {

            // if product accuracy rating is not equal to its previous rating we update
            if (!reviewRequest.getProductAccuracyRating().equals(review.getProductAccuracyRating())) {
                review.setProductAccuracyRating(reviewRequest.getProductAccuracyRating());
            }
        }

        review.calculateOverallRating();
        review.getSeller().calculateAverageRating();
        sellerRepository.save(currentUser.getSeller());

        return reviewMapper.toSellerReviewResponse(sellerReviewRepository.save(review));
    }

    @Override
    @Transactional
    public void deleteSellerReview(Long sellerId, Long reviewId) {

        User currentUser = utils.currentUser();

        // we check if user has already reviewed seller or not
        SellerReview review = sellerReviewRepository.findById(reviewId)
                .orElseThrow(() -> new ReviewNotFoundException("Review doesn't exist"));

        if (!review.getUser().getId().equals(currentUser.getId()) ||
                !review.getSeller().getId().equals(sellerId)) {
            throw new ActionNotAllowedException("You are not authorized to delete this review");
        }

        Seller seller = review.getSeller();

        // we remove from seller, user and re-calculate the rating of seller
        seller.getReviews().remove(review);
        seller.calculateAverageRating();
        sellerRepository.save(seller);

        currentUser.getSellerReviews().remove(review);
        userRepository.save(currentUser);

        sellerReviewRepository.delete(review);
    }
}
