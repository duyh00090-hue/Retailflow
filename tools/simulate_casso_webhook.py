#!/usr/bin/env python3
"""
Giả lập Casso gọi webhook vào ứng dụng, để test mà KHÔNG cần chuyển tiền thật
và không cần ngrok. Chỉ dùng thư viện chuẩn của Python 3.

Ví dụ:
  # khách chuyển đủ 50.000đ cho hóa đơn id 12 (Webhook V2, có chữ ký)
  export CASSO_SECURE_KEY=abc123          # phải trùng với key app đang chạy
  python tools/simulate_casso_webhook.py --invoice 12 --amount 50000

  # Webhook kiểu cũ (header secure-token)
  export CASSO_SECURE_TOKEN=xyz
  python tools/simulate_casso_webhook.py --invoice 12 --amount 50000 --legacy

  # Tự kiểm tra thuật toán ký bằng bộ test mẫu chính thức của Casso
  python tools/simulate_casso_webhook.py --selftest
"""
import argparse
import hashlib
import hmac
import json
import os
import random
import sys
import time
import urllib.error
import urllib.request


def canonical(obj):
    """JSON gọn, key sắp xếp A->Z (đệ quy) - đúng quy định ký của Casso Webhook V2."""
    return json.dumps(obj, sort_keys=True, separators=(",", ":"), ensure_ascii=False)


def sign_v2(body, key, timestamp=None):
    t = str(timestamp or int(time.time() * 1000))
    digest = hmac.new(key.encode(), f"{t}.{canonical(body)}".encode(), hashlib.sha512).hexdigest()
    return f"t={t},v1={digest}"


def selftest():
    body = {"error": 0, "data": {
        "id": 0, "reference": "MA_GIAO_DICH_THU_NGHIEM", "description": "giao dich thu nghiem",
        "amount": 599000, "runningBalance": 25000000, "transactionDateTime": "2024-10-03 15:06:37",
        "accountNumber": "88888888", "bankName": "VPBank", "bankAbbreviation": "VPB",
        "virtualAccountNumber": "", "virtualAccountName": "", "counterAccountName": "NGUYEN VAN A",
        "counterAccountNumber": "8888888888", "counterAccountBankId": "970415",
        "counterAccountBankName": "VietinBank"}}
    key = "mgExMrjj4i7a1p8Cs6LmFbpCd8lbw4sSX4LZXPag7TKazeIogtR90tvWYTkwQbvs"
    expected = ("t=1727948258788,v1=ed0a4bd2e826d5cb69988cdb141e6c1a080e21f3b57eb72cd78192220042b9e7"
                "dde0868fc667faea8e224900fa7904e7c88dfa098032fb2d6b6996856e8b7ff3")
    ok = sign_v2(body, key, 1727948258788) == expected
    print("Selftest chữ ký Casso V2:", "ĐÚNG ✔" if ok else "SAI ✘")
    return 0 if ok else 1


def main():
    p = argparse.ArgumentParser(description="Giả lập webhook Casso")
    p.add_argument("--url", default="http://localhost:8080/api/casso/webhook")
    p.add_argument("--invoice", type=int, help="id hóa đơn (nội dung CK sẽ là HD<id>)")
    p.add_argument("--amount", type=int, default=10000, help="số tiền VND")
    p.add_argument("--content", help="tự đặt nội dung chuyển khoản (ghi đè --invoice)")
    p.add_argument("--txid", type=int, help="id giao dịch Casso (mặc định ngẫu nhiên; gửi lại cùng id để thử chống trùng)")
    p.add_argument("--legacy", action="store_true", help="dùng Webhook cũ: header secure-token, data là mảng")
    p.add_argument("--selftest", action="store_true")
    a = p.parse_args()

    if a.selftest:
        sys.exit(selftest())

    content = a.content or (f"NGUYEN VAN A chuyen khoan HD{a.invoice}" if a.invoice else "giao dich thu nghiem")
    txid = a.txid if a.txid is not None else random.randint(10**6, 10**9)
    now = time.strftime("%Y-%m-%d %H:%M:%S")

    headers = {"Content-Type": "application/json"}
    if a.legacy:
        body = {"error": 0, "data": [{
            "id": txid, "tid": f"FT{txid}", "description": content, "amount": a.amount,
            "cusum_balance": 0, "when": now, "subAccId": "88888888", "bank_sub_acc_id": "88888888"}]}
        headers["secure-token"] = os.environ.get("CASSO_SECURE_TOKEN", "")
    else:
        body = {"error": 0, "data": {
            "id": txid, "reference": f"FT{txid}", "description": content, "amount": a.amount,
            "runningBalance": 0, "transactionDateTime": now, "accountNumber": "88888888",
            "bankName": "MBBank", "bankAbbreviation": "MBB", "virtualAccountNumber": "",
            "virtualAccountName": "", "counterAccountName": "NGUYEN VAN A",
            "counterAccountNumber": "", "counterAccountBankId": "", "counterAccountBankName": ""}}
        headers["X-Casso-Signature"] = sign_v2(body, os.environ.get("CASSO_SECURE_KEY", ""))

    # Gửi đúng chuỗi JSON đã dùng để ký (đây là cách Casso làm)
    req = urllib.request.Request(a.url, data=canonical(body).encode(), headers=headers, method="POST")
    try:
        with urllib.request.urlopen(req, timeout=10) as r:
            print(r.status, r.read().decode())
    except urllib.error.HTTPError as e:
        print(e.code, e.read().decode())
    except urllib.error.URLError as e:
        print("Không kết nối được:", e.reason)


if __name__ == "__main__":
    main()
