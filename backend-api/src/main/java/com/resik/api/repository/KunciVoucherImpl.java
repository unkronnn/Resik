package com.resik.api.repository;

import com.resik.api.entity.Voucher;

class KunciVoucherImpl extends KunciBarisImpl<Voucher> implements KunciVoucher {
    KunciVoucherImpl() { super(Voucher.class); }
}
