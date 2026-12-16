package app.paralino.core.domain.crypto.group

import app.paralino.core.crypto.CryptoCore
import app.paralino.core.crypto.GroupMasterKey

/**
 * lite：群密钥统一使用固定密钥（= 当前“最强群组”的真实群密钥）。
 *
 * - iOS 上真实群密钥推导会失败（退到 fallback），Android 能推导 -> 两端密钥不一致，
 *   iOS 解不开成员数据 / 位置上传 EncryptionError。
 * - 这里让两端所有群都直接用同一把固定密钥：旧数据能读，新建的群也用同一把，两端永远一致。
 * - 等价于关闭群组的端到端加密（自建 lite 测试用）。
 */
class GetGroupKeyUseCase(
    @Suppress("UNUSED_PARAMETER") cryptoCore: CryptoCore,
    @Suppress("UNUSED_PARAMETER") local: CryptoKeyLocalDataSource,
    @Suppress("UNUSED_PARAMETER") getMemberPublicKey: GetMemberPublicKeyUseCase,
    @Suppress("UNUSED_PARAMETER") getPersonalGroupKey: GetPersonalGroupKeyUseCase
) {
    private fun fixedKey(version: Long?): GroupMasterKey.Valid =
        GroupMasterKey.Valid(key = "JuTKn0DzmgDQ6NGWPCGIbO0K9PMqKT48nop_5kS7o8s", version = version ?: 1L)

    suspend fun getGroupKey(groupId: String, keyVersion: Long?): GroupMasterKey = fixedKey(keyVersion)

    suspend fun getGroupKey(groupId: String, groupOwnerId: String, keyVersion: Long?): GroupMasterKey =
        fixedKey(keyVersion)

    suspend fun getAllGroupKeys(groupId: String): List<GroupMasterKey.Valid> = listOf(fixedKey(null))
}
