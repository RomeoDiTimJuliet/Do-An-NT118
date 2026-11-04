const assetPathPrefix = "https://www.figma.com/api/mcp/asset/42a4b1e2-52f3-4107-af75-4fac63e9418e";
const imgIconThungRac = `${assetPathPrefix}/5a0bb.svg`;
const imgIconShare = `${assetPathPrefix}/da219.svg`;
const imgIconHome = `${assetPathPrefix}/face2.svg`;
const imgStar1 = `${assetPathPrefix}/c1a89.svg`;
const imgLine1 = `${assetPathPrefix}/c7f45.svg`;
const imgChecklistClipboard = `${assetPathPrefix}/19f28.svg`;
const imgIconGroupLucideUsers = `${assetPathPrefix}/eab5b.svg`;

type ComponentDanhSachDKhamPhaProps = {
  className?: string;
  state?: "Default" | "Swipe_Left" | "Deleted";
};

function ComponentDanhSachDKhamPha({ className, state = "Default" }: ComponentDanhSachDKhamPhaProps) {
  if (state === "Swipe_Left") {
    return (
      <div className={className || "h-[252px] relative w-[345px]"} data-node-id="422:3940" data-name="State=Swipe_Left">
        <div className="absolute cursor-pointer h-[74px] left-0 top-0 w-[345px]" data-node-id="422:3941" data-name="Item 1 Wrapper">
          <button className="absolute bg-[#ef4444] block h-[74px] left-[255px] overflow-clip rounded-[14px] top-0 w-[90px]" data-node-id="422:3942" data-name="Action / Xóa (Đỏ)">
            <div className="absolute h-[38px] left-[30px] top-[18px] w-[30px]" data-node-id="422:3943" data-name="Icon / Thùng rác">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconThungRac} />
            </div>
          </button>
          <button className="absolute bg-white block border border-[#e8edf5] border-solid h-[74px] left-[-95px] overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-0 w-[345px]" data-node-id="422:3948" data-name="Card / Item 1">
            <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:3949" data-name="Accent" />
            <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] text-left top-[15px] whitespace-nowrap" data-node-id="422:3950">
              Cơ sở dữ liệu SQL
            </p>
            <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] text-left top-[39px] whitespace-nowrap" data-node-id="422:3951">
              50 câu · 40 phút
            </p>
            <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:3953" data-name="Icon / Share">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
            </div>
          </button>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[86px] w-[345px]" data-node-id="422:3956" data-name="Card / Item 2">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:3957" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:3958">
            Mạng máy tính
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:3959">
            40 câu · 35 phút
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:3961" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[172px] w-[345px]" data-node-id="422:3964" data-name="Card / Item 3">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:3965" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:3966">
            Lập trình Android
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:3967">
            60 câu · 45 phút
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:3969" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
      </div>
    );
  }
  if (state === "Deleted") {
    return (
      <button className={className || "block cursor-pointer h-[252px] relative w-[345px]"} data-node-id="422:3972" data-name="State=Deleted">
        <div className="absolute h-[74px] left-[-360px] opacity-0 top-0 w-[345px]" data-node-id="422:3973" data-name="Item 1 Wrapper">
          <div className="absolute bg-[#ef4444] h-[74px] left-[255px] overflow-clip rounded-[14px] top-0 w-[90px]" data-node-id="422:3974" data-name="Action / Xóa (Đỏ)">
            <div className="absolute h-[38px] left-[30px] top-[18px] w-[30px]" data-node-id="422:3975" data-name="Icon / Thùng rác">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconThungRac} />
            </div>
          </div>
          <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-0 w-[345px]" data-node-id="422:3980" data-name="Card / Item 1">
            <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:3981" data-name="Accent" />
            <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] text-left top-[15px] whitespace-nowrap" data-node-id="422:3982">
              Cơ sở dữ liệu SQL
            </p>
            <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] text-left top-[39px] whitespace-nowrap" data-node-id="422:3983">
              50 câu · 40 phút
            </p>
            <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:3985" data-name="Icon / Share">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
            </div>
          </div>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-0 w-[345px]" data-node-id="422:3988" data-name="Card / Item 2">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:3989" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] text-left top-[15px] whitespace-nowrap" data-node-id="422:3990">
            Mạng máy tính
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] text-left top-[39px] whitespace-nowrap" data-node-id="422:3991">
            40 câu · 35 phút
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:3993" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[86px] w-[345px]" data-node-id="422:3996" data-name="Card / Item 3">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:3997" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] text-left top-[15px] whitespace-nowrap" data-node-id="422:3998">
            Lập trình Android
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] text-left top-[39px] whitespace-nowrap" data-node-id="422:3999">
            60 câu · 45 phút
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4001" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
      </button>
    );
  }
  return (
    <div className={className || "h-[252px] relative w-[345px]"} data-node-id="422:3908" data-name="State=Default">
      <div className="absolute h-[74px] left-0 top-0 w-[345px]" data-node-id="422:3909" data-name="Item 1 Wrapper">
        <div className="absolute bg-[#ef4444] h-[74px] left-[255px] opacity-0 overflow-clip rounded-[14px] top-0 w-[90px]" data-node-id="422:3910" data-name="Action / Xóa (Đỏ)">
          <div className="absolute h-[38px] left-[30px] top-[18px] w-[30px]" data-node-id="422:3911" data-name="Icon / Thùng rác">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconThungRac} />
          </div>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-0 w-[345px]" data-node-id="422:3916" data-name="Card / Item 1">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:3917" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:3918">
            Cơ sở dữ liệu SQL
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:3919">
            50 câu · 40 phút
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:3921" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
      </div>
      <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[86px] w-[345px]" data-node-id="422:3924" data-name="Card / Item 2">
        <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:3925" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:3926">
          Mạng máy tính
        </p>
        <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:3927">
          40 câu · 35 phút
        </p>
        <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:3929" data-name="Icon / Share">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
        </div>
      </div>
      <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[172px] w-[345px]" data-node-id="422:3932" data-name="Card / Item 3">
        <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:3933" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:3934">
          Lập trình Android
        </p>
        <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:3935">
          60 câu · 45 phút
        </p>
        <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:3937" data-name="Icon / Share">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
        </div>
      </div>
    </div>
  );
}

export default function Screen401KhamPhaD() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:983" data-name="SCREEN 4 | 01 • Khám phá đề">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:984" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute bg-[#edebff] left-[330px] rounded-[20px] size-[40px] top-[49px]" data-node-id="422:985" data-name="Avatar / open profile" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[350px] text-[#6158ef] text-[14px] text-center top-[60px] w-[38px]" data-node-id="422:986" style={{ fontVariationSettings: '"wdth" 100' }}>
        ĐN
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[22px] top-[54px] w-[292px]" data-node-id="422:987" style={{ fontVariationSettings: '"wdth" 100' }}>
        Khám phá đề
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[342px]" data-node-id="422:988" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tìm và bắt đầu kiểm tra
      </p>
      <div className="absolute bg-white h-[74px] left-0 top-[778px] w-[393px]" data-node-id="422:989" data-name="BOTTOM NAV • 4 mục" />
      <div className="absolute bg-[#e5eaf3] h-px left-0 top-[778px] w-[393px]" data-node-id="422:990" data-name="Rectangle" />
      <div className="absolute left-[37px] size-[24px] top-[789.5px]" data-node-id="422:991" data-name="Icon / home">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconHome} />
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[49px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:993" style={{ fontVariationSettings: '"wdth" 100' }}>
        Trang chủ
      </p>
      <div className="absolute left-[135px] overflow-clip size-[24px] top-[789.5px]" data-node-id="422:994" data-name="Icon / library">
        <div className="absolute contents left-[1.53px] top-0" data-node-id="422:995" data-name="Flashcard / Custom icon">
          <div className="absolute border-[0.462px] border-black border-solid h-[20.308px] left-[1.53px] pointer-events-none rounded-[1.846px] top-[3.69px] w-[12.923px]" data-node-id="422:996">
            <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.846px]" />
            <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.846px_0.277px_rgba(0,0,0,0.2)]" />
          </div>
          <div className="absolute border-[0.462px] border-black border-solid h-[20.308px] left-[1.53px] pointer-events-none rounded-[1.846px] top-[3.69px] w-[12.923px]" data-node-id="422:997">
            <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.846px]" />
            <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.846px_1.846px_rgba(0,0,0,0.2)]" />
          </div>
          <div className="absolute flex h-[22.243px] items-center justify-center left-[2.64px] top-[0.88px] w-[16.253px]" data-node-id="422:998">
            <div className="flex-none rotate-10">
              <div className="border-[0.462px] border-black border-solid h-[20.308px] pointer-events-none relative rounded-[1.846px] w-[12.923px]">
                <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.846px]" />
                <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.846px_0.277px_rgba(0,0,0,0.2)]" />
              </div>
            </div>
          </div>
          <div className="absolute flex h-[23.503px] items-center justify-center left-[3.38px] top-0 w-[19.089px]" data-node-id="422:999">
            <div className="flex-none rotate-20">
              <div className="bg-[#d9d9d9] border-[0.462px] border-black border-solid h-[20.308px] relative rounded-[1.846px] w-[12.923px]" />
            </div>
          </div>
          <div className="absolute flex items-center justify-center left-[8.92px] size-[9.465px] top-[4.62px]" data-node-id="422:1000">
            <div className="flex-none rotate-20">
              <div className="relative size-[7.385px]">
                <div className="absolute inset-[0_2.45%_9.55%_2.45%]">
                  <img alt="" className="block max-w-none size-full" src={imgStar1} />
                </div>
              </div>
            </div>
          </div>
          <div className="absolute flex h-[4.473px] items-center justify-center left-[6.15px] top-[12px] w-[11.631px]" data-node-id="422:1001">
            <div className="flex-none rotate-[21.04deg]">
              <div className="h-0 relative w-[12.462px]">
                <div className="absolute inset-[-0.18px_0_0_0]">
                  <img alt="" className="block max-w-none size-full" src={imgLine1} />
                </div>
              </div>
            </div>
          </div>
          <div className="absolute flex h-[6.964px] items-center justify-center left-[4.98px] top-[13.88px] w-[9.836px]" data-node-id="422:1002">
            <div className="flex-none rotate-[21.04deg]">
              <p className="[word-break:break-word] font-['Inter:Regular'] font-normal leading-[normal] not-italic relative text-[#141414] text-[3.231px] whitespace-nowrap">Abc...</p>
            </div>
          </div>
        </div>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[147px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:1003" style={{ fontVariationSettings: '"wdth" 100' }}>
        Flashcard
      </p>
      <div className="absolute bg-[#edebff] h-[30px] left-[213px] rounded-[14px] top-[786.5px] w-[64px]" data-node-id="422:1004" data-name="Selected" />
      <div className="absolute left-[233px] overflow-clip size-[24px] top-[789.5px]" data-node-id="422:1005" data-name="Icon / check">
        <div className="absolute h-[24px] left-[0.92px] top-0 w-[22.154px]" data-node-id="422:1006" data-name="Checklist / clipboard">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgChecklistClipboard} />
        </div>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[245px] text-[#6158ef] text-[10px] text-center top-[824px] w-[86px]" data-node-id="422:1010" style={{ fontVariationSettings: '"wdth" 100' }}>
        Luyện đề
      </p>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[343px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:1011" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhóm
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] rounded-[13px] top-[135px] w-[345px]" data-node-id="422:1012" data-name="Search tests" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[41px] text-[14px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[152px] w-[294px]" data-node-id="422:1013" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tìm theo tên hoặc mã đề...
      </p>
      <div className="absolute bg-[#edebff] h-[26px] left-[24px] rounded-[13px] top-[201px] w-[96px]" data-node-id="422:1014" data-name="Pill Khám phá" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[72px] text-[#6158ef] text-[11px] text-center top-[206px] w-[90px]" data-node-id="422:1015" style={{ fontVariationSettings: '"wdth" 100' }}>
        Khám phá
      </p>
      <div className="absolute bg-white h-[26px] left-[131px] rounded-[13px] top-[201px] w-[100px]" data-node-id="422:1016" data-name="Pill Bài của tôi" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[181px] text-[11px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[206px] w-[94px]" data-node-id="422:1017" style={{ fontVariationSettings: '"wdth" 100' }}>
        Bài của tôi
      </p>
      <div className="absolute bg-white h-[26px] left-[239px] rounded-[13px] top-[201px] w-[94px]" data-node-id="422:1018" data-name="Pill Đã làm" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[286px] text-[11px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[206px] w-[88px]" data-node-id="422:1019" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đã làm
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[16px] top-[267px] w-[342px]" data-node-id="422:1020" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đề kiểm tra
      </p>
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[69px] left-[4px] top-[781px] w-[89px]" data-node-id="422:1021" data-name="PROTOTYPE / Bottom nav 0" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[69px] left-[298px] top-[781px] w-[89px]" data-node-id="422:1022" data-name="PROTOTYPE / Bottom nav 3" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[325px] top-[47.5px] w-[52px]" data-node-id="422:1023" data-name="PROTOTYPE / Avatar / hồ sơ" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[325px] top-[47.5px] w-[52px]" data-node-id="422:1024" data-name="PROTOTYPE / Avatar / hồ sơ" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[325px] top-[47.5px] w-[52px]" data-node-id="422:1025" data-name="PROTOTYPE / Avatar / hồ sơ" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[325px] top-[47.5px] w-[52px]" data-node-id="422:1026" data-name="PROTOTYPE / Avatar / hồ sơ" />
      <div className="absolute left-[331px] size-[24px] top-[789.5px]" data-node-id="422:1027" data-name="Icon / group (Lucide users)">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconGroupLucideUsers} />
      </div>
      <button className="absolute bg-black block border border-black border-solid cursor-pointer h-[48px] left-[131px] opacity-0 rounded-[13px] top-[190px] w-[100px]" data-node-id="422:1029" data-name="PROTOTYPE / Bài của tôi • in-place" />
      <button className="absolute bg-black block border border-black border-solid cursor-pointer h-[48px] left-[239px] opacity-0 rounded-[13px] top-[190px] w-[94px]" data-node-id="422:1030" data-name="PROTOTYPE / Đã làm • in-place" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[69px] left-[102px] top-[781px] w-[89px]" data-node-id="422:1031" data-name="PROTOTYPE / Bottom nav 1 • route" />
      <ComponentDanhSachDKhamPha className="absolute h-[252px] left-[24px] top-[308px] w-[345px]" />
    </div>
  );
}
SUPER CRITICAL: The generated React+Tailwind code MUST be converted to match the target project's technology stack and styling system.
1. Analyze the target codebase to identify: technology stack, styling approach, component patterns, and design tokens
2. Convert React syntax to the target framework/library
3. Transform all Tailwind classes to the target styling system while preserving exact visual design
4. Follow the project's existing patterns and conventions
DO NOT install any Tailwind as a dependency unless the user instructs you to do so.

Node ids have been added to the code as data attributes, e.g. `data-node-id="1:2"`.
The generated code contains image and SVG URL constants, e.g. const image = `${assetPathPrefix}/<asset file name>`, where assetPathPrefix is declared once at the top of the code and every asset URL interpolates it. These URLs are temporary download sources and expire after 7 days. Download each asset into the project with curl -L, then replace its URL in the generated code with a reference to the downloaded asset. Never use the temporary URLs as runtime image sources.
