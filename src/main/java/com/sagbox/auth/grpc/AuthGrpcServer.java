package com.sagbox.auth.grpc;

import com.sagbox.auth.entity.User;
import com.sagbox.auth.repository.UserRepository;
import com.sagbox.auth.security.JwtProvider;
import com.sagbox.proto.auth.*;
import io.grpc.stub.StreamObserver;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import java.time.ZoneOffset;
import java.util.List;

/**
 * gRPC server implementation for the AuthGrpcService defined in auth.proto.
 *
 * @GrpcService — registers this class as a gRPC service endpoint.
 * It listens on port 9001 (configured in application.yml).
 *
 * How gRPC works (simplified):
 * 1. Client (e.g., Payment Service) creates a "stub" from the generated code
 * 2. Calls stub.validateToken(request) — this sends a binary Protobuf message over HTTP/2
 * 3. This server receives it, processes it, and sends back a response
 * 4. Client gets a typed response object — no JSON parsing, no string matching
 *
 * AuthGrpcServiceGrpc.AuthGrpcServiceImplBase is the auto-generated abstract class
 * from auth.proto. We override its methods to provide the actual logic.
 */
@GrpcService
@RequiredArgsConstructor
@Slf4j
public class AuthGrpcServer extends AuthGrpcServiceGrpc.AuthGrpcServiceImplBase {

    private final JwtProvider jwtProvider;
    private final UserRepository userRepository;

    /**
     * Validate a JWT token and return user info if valid.
     * Called by every other service on every incoming request.
     *
     * StreamObserver is gRPC's way of sending responses.
     * onNext() sends the response, onCompleted() signals "done".
     */
    @Override
    public void validateToken(ValidateTokenRequest request,
                              StreamObserver<ValidateTokenResponse> responseObserver) {
        try {
            if (jwtProvider.isTokenValid(request.getToken())) {
                Claims claims = jwtProvider.parseToken(request.getToken());
                String userId = claims.getSubject();

                User user = userRepository.findById(userId).orElse(null);
                if (user != null) {
                    responseObserver.onNext(ValidateTokenResponse.newBuilder()
                            .setValid(true)
                            .setUser(toUserInfo(user))
                            .build());
                } else {
                    responseObserver.onNext(ValidateTokenResponse.newBuilder()
                            .setValid(false)
                            .setError("User not found")
                            .build());
                }
            } else {
                responseObserver.onNext(ValidateTokenResponse.newBuilder()
                        .setValid(false)
                        .setError("Invalid or expired token")
                        .build());
            }
        } catch (Exception e) {
            log.error("gRPC ValidateToken error", e);
            responseObserver.onNext(ValidateTokenResponse.newBuilder()
                    .setValid(false)
                    .setError(e.getMessage())
                    .build());
        }
        responseObserver.onCompleted();
    }

    /**
     * Look up a user by ID.
     * Used when a service has a userId and needs user details.
     */
    @Override
    public void getUserById(GetUserByIdRequest request,
                            StreamObserver<UserInfo> responseObserver) {
        User user = userRepository.findById(request.getUserId()).orElse(null);
        if (user != null) {
            responseObserver.onNext(toUserInfo(user));
        } else {
            responseObserver.onError(
                    io.grpc.Status.NOT_FOUND
                            .withDescription("User not found: " + request.getUserId())
                            .asRuntimeException());
            return;
        }
        responseObserver.onCompleted();
    }

    /**
     * Batch lookup users by IDs.
     * Used by Chat Service to resolve member names in a room.
     */
    @Override
    public void getUsersByIds(GetUsersByIdsRequest request,
                              StreamObserver<GetUsersByIdsResponse> responseObserver) {
        List<User> users = userRepository.findByIdIn(request.getUserIdsList());
        GetUsersByIdsResponse.Builder response = GetUsersByIdsResponse.newBuilder();
        for (User user : users) {
            response.addUsers(toUserInfo(user));
        }
        responseObserver.onNext(response.build());
        responseObserver.onCompleted();
    }

    // Convert JPA entity to Protobuf message
    private UserInfo toUserInfo(User user) {
        return UserInfo.newBuilder()
                .setId(user.getId())
                .setEmail(user.getEmail())
                .setName(user.getName() != null ? user.getName() : "")
                .setRole(user.getRole().name())
                .setIsVerified(user.isVerified())
                .setCreatedAt(user.getCreatedAt()
                        .toInstant(ZoneOffset.UTC).toEpochMilli())
                .build();
    }
}
