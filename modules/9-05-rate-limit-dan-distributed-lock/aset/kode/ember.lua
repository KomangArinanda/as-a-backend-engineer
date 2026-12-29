-- Token bucket untuk satu user.
-- KEYS[1] = key ember milik user
-- ARGV[1] = kapasitas ember, ARGV[2] = jeda isi 1 token (milidetik)
-- Jawaban: 1 bila request diizinkan, 0 bila ditolak.
local kapasitas = tonumber(ARGV[1])
local jeda = tonumber(ARGV[2])

local jam = redis.call('TIME')                      -- jam milik Redis
local kini = jam[1] * 1000 + math.floor(jam[2] / 1000)

local data = redis.call('HMGET', KEYS[1], 'token', 'waktu')
local token = tonumber(data[1]) or kapasitas        -- user baru: ember penuh
local waktu = tonumber(data[2]) or kini
local izin = 0

-- ISI 1: tambahkan token sesuai waktu yang sudah lewat,
--        tetapi jangan melebihi kapasitas.

-- ISI 2: bila token minimal 1, ambil 1 token dan izinkan (izin = 1).

redis.call('HSET', KEYS[1], 'token', token, 'waktu', kini)
redis.call('PEXPIRE', KEYS[1], kapasitas * jeda)    -- ember yang lama diam dibuang
return izin
