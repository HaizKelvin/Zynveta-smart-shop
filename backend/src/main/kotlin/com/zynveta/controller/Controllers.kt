package com.zynveta.controller

import com.zynveta.config.AuthPrincipal
import com.zynveta.config.JwtTokenService
import com.zynveta.domain.ShopEntity
import com.zynveta.domain.UserEntity
import com.zynveta.dto.AnchorResponse
import com.zynveta.dto.AuthLoginRequest
import com.zynveta.dto.AuthLoginResponse
import com.zynveta.dto.ParsedTransactionDto
import com.zynveta.dto.PublicCreditProofResponse
import com.zynveta.dto.RegisterShopRequest
import com.zynveta.dto.SyncBatchRequest
import com.zynveta.dto.SyncBatchResponse
import com.zynveta.repository.ShopRepository
import com.zynveta.repository.UserRepository
import com.zynveta.service.BlockchainAnchorService
import com.zynveta.service.GeminiSpeechParserService
import com.zynveta.service.SyncBatchService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.util.UUID

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val shopRepository: ShopRepository,
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenService: JwtTokenService
) {
    @PostMapping("/register")
    fun register(@Valid @RequestBody request: RegisterShopRequest): ResponseEntity<AuthLoginResponse> {
        require(userRepository.findByPhoneNumber(request.phoneNumber).isEmpty) {
            "Phone number already registered"
        }
        val shopCode = "ZYN-${(1000..9999).random()}"
        val shop = shopRepository.save(
            ShopEntity(
                shopCode = shopCode,
                name = request.shopName.trim(),
                ownerName = request.ownerName.trim()
            )
        )
        val user = userRepository.save(
            UserEntity(
                shop = shop,
                phoneNumber = request.phoneNumber.trim(),
                pinHash = passwordEncoder.encode(request.pin)
            )
        )
        val token = jwtTokenService.issueToken(user.id!!, shop.id!!, user.phoneNumber, user.role)
        return ResponseEntity.status(HttpStatus.CREATED).body(
            AuthLoginResponse(token, shop.id.toString(), shop.shopCode, shop.name)
        )
    }

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: AuthLoginRequest): AuthLoginResponse {
        val user = userRepository.findByPhoneNumber(request.phoneNumber.trim())
            .orElseThrow { IllegalArgumentException("Invalid phone number or PIN") }
        require(passwordEncoder.matches(request.pin, user.pinHash)) {
            "Invalid phone number or PIN"
        }
        val shop = user.shop
        val token = jwtTokenService.issueToken(user.id!!, shop.id!!, user.phoneNumber, user.role)
        return AuthLoginResponse(token, shop.id.toString(), shop.shopCode, shop.name)
    }
}

@RestController
@RequestMapping("/api/v1/ai")
class AiParseController(
    private val parserService: GeminiSpeechParserService
) {
    @PostMapping("/parse-transaction", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun parseTransaction(
        @RequestPart(value = "transcript", required = false) transcript: String?,
        @RequestPart(value = "inventoryContext", required = false) inventoryContext: String?,
        @RequestPart(value = "audio", required = false) audioFile: MultipartFile?
    ): ParsedTransactionDto {
        return parserService.parse(
            transcript = transcript,
            inventoryContextJson = inventoryContext,
            audioBytes = audioFile?.bytes,
            audioMimeType = audioFile?.contentType
        )
    }
}

@RestController
@RequestMapping("/api/v1/sync")
class SyncController(
    private val syncBatchService: SyncBatchService
) {
    @PostMapping("/batch")
    fun syncBatch(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @Valid @RequestBody request: SyncBatchRequest
    ): SyncBatchResponse {
        return syncBatchService.processBatch(principal.shopId, request)
    }
}

@RestController
@RequestMapping("/api/v1/blockchain")
class BlockchainController(
    private val anchorService: BlockchainAnchorService
) {
    @PostMapping("/anchor/{shopId}")
    fun anchorShopBatch(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable shopId: UUID
    ): AnchorResponse {
        require(principal.shopId == shopId) { "Forbidden: cannot anchor another shop's batch" }
        return anchorService.anchorPendingBatchForShop(shopId)
    }
}

@RestController
@RequestMapping("/api/v1/public")
class PublicVerificationController(
    private val anchorService: BlockchainAnchorService
) {
    @GetMapping("/verify-credit/{shopCode}")
    fun verifyCredit(@PathVariable shopCode: String): PublicCreditProofResponse {
        return anchorService.buildPublicCreditProof(shopCode)
    }
}
