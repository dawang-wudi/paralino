package app.paralino.core.domain.crypto.group

import app.paralino.core.crypto.CryptoCore
import app.paralino.core.crypto.GroupMasterKey

/**
 * lite 联调：群密钥统一使用固定密钥（32 字节全 0 的 base64）。
 *
 * 之前 Android 能推导出真实群密钥、iOS 推导失败会退到固定密钥，两端密钥不一致，
 * 导致 iOS 解不开成员数据、位置上传也会 EncryptionError（白屏/无位置）。
 * 这里让两端都用同一把固定 key —— 等价于「关掉群组加密」，但数据结构不变。
 */
class GetGroupKeyUseCase(
    @Suppress("UNUSED_PARAMETER") cryptoCore: CryptoCore,
    @Suppress("UNUSED_PARAMETER") local: CryptoKeyLocalDataSource,
    @Suppress("UNUSED_PARAMETER") getMemberPublicKey: GetMemberPublicKeyUseCase,
    @Suppress("UNUSED_PARAMETER") getPersonalGroupKey: GetPersonalGroupKeyUseCase
) {
    private fun fallbackKey(version: Long?): GroupMasterKey.Valid =
        GroupMasterKey.Valid(key = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA", version = version ?: 1L)

    suspend fun getGroupKey(groupId: String, keyVersion: Long?): GroupMasterKey {
        return fallbackKey(keyVersion)
    }

    suspend fun getGroupKey(
        groupId: String,
        groupOwnerId: String,
        keyVersion: Long?
    ): GroupMasterKey {
        return fallbackKey(keyVersion)
    }

    suspend fun getAllGroupKeys(groupId: String): List<GroupMasterKey.Valid> {
        return listOf(fallbackKey(null))
    }
}
