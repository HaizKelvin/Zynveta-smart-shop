// SPDX-License-Identifier: MIT
pragma solidity ^0.8.24;

/**
 * @title DukaAuditLedger
 * @notice Gas-optimized on-chain Merkle root registry for Zynveta shop audit batches.
 *         Designed for EVM Layer-2 networks such as Celo Alfajores and Polygon Amoy.
 *         Shopkeepers never hold wallets or pay gas: an authorized backend relayer
 *         periodically anchors batched SHA-256 transaction Merkle roots and summary totals.
 */
contract DukaAuditLedger {
    struct BatchRecord {
        bytes32 merkleRoot;
        uint256 txCount;
        uint256 totalSalesKes;
        uint256 totalDeniKes;
        uint256 timestamp;
    }

    error UnauthorizedRelayer(address caller);
    error UnauthorizedOwner(address caller);
    error ZeroAddress();
    error InvalidMerkleRoot();
    error EmptyBatch();

    event BatchAnchored(
        bytes32 indexed shopIdHash,
        bytes32 indexed merkleRoot,
        uint256 txCount,
        uint256 timestamp
    );

    event RelayerUpdated(address indexed previousRelayer, address indexed newRelayer);
    event OwnershipTransferred(address indexed previousOwner, address indexed newOwner);

    address public owner;
    address public relayer;

    /// @notice Mapping from keccak256(shopId) to chronological anchored batch proofs.
    mapping(bytes32 => BatchRecord[]) public shopBatches;

    /// @dev O(1) lookup index (1-based; 0 means not anchored) for Merkle root verification.
    mapping(bytes32 => mapping(bytes32 => uint256)) private merkleRootIndexPlusOne;

    modifier onlyOwner() {
        if (msg.sender != owner) revert UnauthorizedOwner(msg.sender);
        _;
    }

    modifier onlyRelayer() {
        if (msg.sender != relayer) revert UnauthorizedRelayer(msg.sender);
        _;
    }

    /**
     * @param initialRelayer Backend gas-relayer wallet authorized to submit anchored batches.
     */
    constructor(address initialRelayer) {
        if (initialRelayer == address(0)) revert ZeroAddress();
        owner = msg.sender;
        relayer = initialRelayer;
        emit OwnershipTransferred(address(0), msg.sender);
        emit RelayerUpdated(address(0), initialRelayer);
    }

    /**
     * @notice Anchors a new batch of offline-synced, hash-chain-verified shop transactions.
     * @param shopIdHash keccak256 hash of the off-chain shop UUID.
     * @param merkleRoot SHA-256 Merkle root computed over the ordered batch transaction hashes.
     * @param txCount Number of transactions included in this batch.
     * @param totalSalesKes Aggregate sales value in Kenyan Shillings (KES) for this batch.
     * @param totalDeniKes Aggregate credit/deni balance issued in KES for this batch.
     */
    function anchorBatch(
        bytes32 shopIdHash,
        bytes32 merkleRoot,
        uint256 txCount,
        uint256 totalSalesKes,
        uint256 totalDeniKes
    ) external onlyRelayer {
        if (merkleRoot == bytes32(0)) revert InvalidMerkleRoot();
        if (txCount == 0) revert EmptyBatch();

        uint256 batchTimestamp = block.timestamp;
        shopBatches[shopIdHash].push(
            BatchRecord({
                merkleRoot: merkleRoot,
                txCount: txCount,
                totalSalesKes: totalSalesKes,
                totalDeniKes: totalDeniKes,
                timestamp: batchTimestamp
            })
        );

        unchecked {
            merkleRootIndexPlusOne[shopIdHash][merkleRoot] = shopBatches[shopIdHash].length;
        }

        emit BatchAnchored(shopIdHash, merkleRoot, txCount, batchTimestamp);
    }

    /**
     * @notice Verifies in O(1) whether a given Merkle root was anchored for a shop.
     * @param shopIdHash keccak256 hash of the shop UUID.
     * @param merkleRoot Merkle root to verify.
     * @return exists True if the root exists on-chain for this shop.
     * @return timestamp Block timestamp when the root was anchored (0 if not found).
     */
    function verifyMerkleRoot(
        bytes32 shopIdHash,
        bytes32 merkleRoot
    ) external view returns (bool exists, uint256 timestamp) {
        uint256 indexPlusOne = merkleRootIndexPlusOne[shopIdHash][merkleRoot];
        if (indexPlusOne == 0) {
            return (false, 0);
        }
        unchecked {
            return (true, shopBatches[shopIdHash][indexPlusOne - 1].timestamp);
        }
    }

    /**
     * @notice Returns the total number of batches anchored for a shop.
     */
    function getBatchCount(bytes32 shopIdHash) external view returns (uint256) {
        return shopBatches[shopIdHash].length;
    }

    /**
     * @notice Returns the most recently anchored batch record for a shop.
     */
    function getLatestBatch(bytes32 shopIdHash) external view returns (BatchRecord memory) {
        uint256 count = shopBatches[shopIdHash].length;
        require(count > 0, "No batches anchored");
        unchecked {
            return shopBatches[shopIdHash][count - 1];
        }
    }

    /**
     * @notice Rotates the authorized backend relayer address.
     */
    function setRelayer(address newRelayer) external onlyOwner {
        if (newRelayer == address(0)) revert ZeroAddress();
        address previous = relayer;
        relayer = newRelayer;
        emit RelayerUpdated(previous, newRelayer);
    }

    /**
     * @notice Transfers contract ownership to a new administrative address.
     */
    function transferOwnership(address newOwner) external onlyOwner {
        if (newOwner == address(0)) revert ZeroAddress();
        address previous = owner;
        owner = newOwner;
        emit OwnershipTransferred(previous, newOwner);
    }
}
