package net.sonien

import org.chenliang.oggus.ogg.OggPage
import org.chenliang.oggus.opus.AudioDataPacket
import org.chenliang.oggus.opus.CommentHeader
import org.chenliang.oggus.opus.IdHeader
import org.jcodec.common.io.FileChannelWrapper
import org.jcodec.containers.mkv.demuxer.MKVDemuxer
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * RFC 6716 : OPUS 오디오 코덱 정의
 * - https://datatracker.ietf.org/doc/html/rfc6716
 *
 * RFC 7845 : OGG 컨테이너 구조 + OPUS 오디오 적재
 * - https://datatracker.ietf.org/doc/html/rfc7845
 *
 * MKV 컨테이너 구조 ( WebM 호환 )
 * - https://www.matroska.org/technical/codec_specs.html
 *
 * jcodec : WebM demux
 * - https://github.com/jcodec/jcodec.git
 *
 * oggus : Ogg mux
 * - https://github.com/leonfancy/oggus.git
 *
 */
fun main() {
//    FileInputStream("src/main/resources/sample_01.webm").use { stream ->
//        stream.channel.use { channel ->
//            FileChannelWrapper(channel).use { fileChannel ->
//                MKVDemuxer(fileChannel).use { demuxer ->
//                    demuxer.audioTracks[0].let { t ->
//                        val track = t as MKVDemuxer.AudioTrack
//                        while (true) {
//                            val frame = track.nextFrame() ?: break
//                            val data = frame.data.array().sliceArray(frame.data.arrayOffset()..< (frame.data.limit() + frame.data.arrayOffset()))
//                            println("${data[0].toHexString()} ${data.size} bytes ${frame.pts}ms")
//                        }
//                    }
//                }
//            }
//        }
//    }

//    OggOpusStream.from("src/main/resources/nokiatune.opus").let { stream ->
//        while (true) {
//            val packet = stream.readAudioPacket() ?: break
//            packet.opusPackets.forEach { opusPacket ->
//                opusPacket.frames.forEach { frame ->
//                    println("${frame.size} bytes")
//                }
//            }
//        }
//    }

    val serialNo = 2974451529
    var seqNo = 0L

    fun newOggPage(): OggPage {
        return OggPage.empty().apply {
            serialNum = serialNo
            seqNum = seqNo++
        }
    }

    FileOutputStream("src/main/resources/output.ogg").use { fos ->
        fos.write(
            newOggPage().apply {
                setBOS()
                addDataPacket(
                    IdHeader.emptyHeader().apply {
                        majorVersion = 0
                        minorVersion = 1
                        channelCount = 2
                        inputSampleRate = 48000
                        channelMappingFamily = 0
//                        preSkip = 312
                    }.dump(),
                )
            }.dump(),
        )

        fos.write(
            newOggPage().apply {
                addDataPacket(
                    CommentHeader.emptyHeader().apply {
//                        vendor = "Lavf58.76.100 "
//                        addTag("encoder", "Lavc58.134.100 libopus")
//                        addTag("title", "Nokialogo_realpf_long")
//                        addTag("encoded_by", "iTunes v4.7")
//                        addTag("DESCRIPTION", "000003F3 00000561 00002FE6 00004C7D 0000092F 00000914 00006289 00007E0D 0000047D 0000092F")
//                        addTag("album", "Nokia Final")
//                        addTag("composer", "Ryuichi Sakamoto")
//                        addTag("artist", "Ryuichi Sakamoto")
//                        addTag("id3v2_priv.AverageLevel", "\\x94\\x0f\\x00\\x00")
//                        addTag("id3v2_priv.PeakValue", "\\x84}\\x00\\x00")
                    }.dump(),
                )
            }.dump(),
        )

        FileInputStream("src/main/resources/sample_01.webm").use { stream ->
            stream.channel.use { channel ->
                FileChannelWrapper(channel).use { fileChannel ->
                    MKVDemuxer(fileChannel).use { demuxer ->
                        demuxer.audioTracks[0].let { t ->
                            var page = newOggPage()
                            var numOfFrames = 0
                            var accumulatedPosition = 0L

                            val track = t as MKVDemuxer.AudioTrack
                            while (true) {
                                val frame = track.nextFrame() ?: break
                                val data = frame.data.array().sliceArray(frame.data.arrayOffset()..< (frame.data.limit() + frame.data.arrayOffset()))
                                val audioPacket = AudioDataPacket.from(data, 1)
                                page.addDataPacket(audioPacket.dump())

                                if (++numOfFrames == 50) {
                                    accumulatedPosition += (960 * numOfFrames)
                                    page.granulePosition = accumulatedPosition
                                    fos.write(page.dump())

                                    numOfFrames = 0
                                    page = newOggPage()
                                }
                            }

                            accumulatedPosition += (960 * numOfFrames)
                            page.granulePosition = accumulatedPosition
                            page.setEOS()
                            fos.write(page.dump())
                        }
                    }
                }
            }
        }
    }
}

